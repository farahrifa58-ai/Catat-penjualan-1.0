const { test, before, after, beforeEach } = require('node:test');
const fs = require('node:fs');
const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require('@firebase/rules-unit-testing');

const PROJECT_ID = process.env.GCP_PROJECT || 'demo-no-project';
const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || '127.0.0.1:8085'
).split(':');
const emulatorPort = parseInt(emulatorPortStr, 10);

const ADMIN_UID = 'admin_uid_001';
const ADMIN_EMAIL = 'farahrifa58@gmail.com';
const ALICE_UID = 'alice_uid_001';
const ALICE_EMAIL = 'alice@example.com';
const BOB_UID = 'bob_uid_002';
const BOB_EMAIL = 'bob@example.com';

const pastDate = () => new Date(Date.now() - 2000);
const futureDate = () => new Date(Date.now() + 120000);

let testEnv;

before(async () => {
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      host: emulatorHost,
      port: emulatorPort,
      rules: fs.readFileSync('./firestore.rules', 'utf8'),
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function adminDb() {
  return testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
}

function unverifiedAdminDb() {
  return testEnv
    .authenticatedContext('spoof_admin', {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
}

function buyerDb(uid, email) {
  return testEnv
    .authenticatedContext(uid, {
      email,
      email_verified: true,
    })
    .firestore();
}

function anonDb() {
  return testEnv.unauthenticatedContext().firestore();
}

function makeUserProfile(uid, email, licenseCode, deviceId = 'device-aaa-111') {
  const now = pastDate();
  return {
    userId: uid,
    email,
    businessName: 'Dapur Bu Alice',
    tagline: 'Jajanan Rumahan',
    iconKey: 'utensils',
    colorKey: 'emerald',
    licenseCode,
    registeredDeviceId: deviceId,
    active: true,
    seededDefaults: false,
    createdAt: now,
    updatedAt: now,
  };
}

// === 1. UNAUTHENTICATED ACCESS DENIED ===
test('unauthenticated users are denied on all collections', async () => {
  const db = anonDb();
  await assertFails(db.collection('activation_codes').doc('APP-1234-ABCD').get());
  await assertFails(db.collection('activation_codes').get());
  await assertFails(db.collection('users').doc(ALICE_UID).get());
  await assertFails(db.collection('users').get());
  await assertFails(db.collection('users').doc(ALICE_UID).collection('menus').get());
  await assertFails(db.collection('admins').doc(ADMIN_UID).get());
});

// === 2. ADMIN VERIFICATION & ACTIVATION CODE GENERATION ===
test('verified admin can create, list, and delete activation codes; spoofed unverified admin is denied', async () => {
  const aDb = adminDb();
  const spoofDb = unverifiedAdminDb();
  const codeId = 'APP-TEST-1001';

  await assertFails(
    spoofDb.collection('activation_codes').doc(codeId).set({
      status: 'available',
      createdByUid: 'spoof_admin',
      createdAt: pastDate(),
    })
  );

  await assertSucceeds(
    aDb.collection('activation_codes').doc(codeId).set({
      status: 'available',
      createdByUid: ADMIN_UID,
      createdAt: pastDate(),
    })
  );

  // Tampered future timestamp rejected
  await assertFails(
    aDb.collection('activation_codes').doc('APP-FUTR-9999').set({
      status: 'available',
      createdByUid: ADMIN_UID,
      createdAt: futureDate(),
    })
  );

  // Admin can list all codes (matches AuthLicenseRepository.observeAllActivationCodes)
  await assertSucceeds(aDb.collection('activation_codes').orderBy('createdAt', 'desc').get());

  // Buyer cannot create or list activation codes
  const aliceDb = buyerDb(ALICE_UID, ALICE_EMAIL);
  await assertFails(
    aliceDb.collection('activation_codes').doc('APP-HACK-0001').set({
      status: 'available',
      createdByUid: ALICE_UID,
      createdAt: pastDate(),
    })
  );
  await assertFails(aliceDb.collection('activation_codes').get());
});

// === 3. ATOMIC ACTIVATION CODE REDEMPTION + USER CREATION ===
test('buyer cannot create user without atomic code redemption, succeeds with atomic batch, and code becomes terminal locked', async () => {
  const aDb = adminDb();
  const aliceDb = buyerDb(ALICE_UID, ALICE_EMAIL);
  const bobDb = buyerDb(BOB_UID, BOB_EMAIL);
  const codeId = 'APP-ABCD-5678';

  await assertSucceeds(
    aDb.collection('activation_codes').doc(codeId).set({
      status: 'available',
      createdByUid: ADMIN_UID,
      createdAt: pastDate(),
    })
  );

  // Alice can inspect available code and non-existent code cleanly
  await assertSucceeds(aliceDb.collection('activation_codes').doc(codeId).get());
  await assertSucceeds(aliceDb.collection('activation_codes').doc('APP-NONE-0000').get());

  // Direct Google Sign-In (OPEN-ACCESS): Alice can create her own profile, Bob cannot create Alice's
  await assertSucceeds(
    aliceDb.collection('users').doc(ALICE_UID).set(makeUserProfile(ALICE_UID, ALICE_EMAIL, 'OPEN-ACCESS'))
  );
  await assertFails(
    bobDb.collection('users').doc(ALICE_UID).set(makeUserProfile(ALICE_UID, ALICE_EMAIL, 'OPEN-ACCESS'))
  );
  await testEnv.clearFirestore();
  await assertSucceeds(
    aDb.collection('activation_codes').doc(codeId).set({
      status: 'available',
      createdByUid: ADMIN_UID,
      createdAt: pastDate(),
    })
  );

  // Alice cannot create user doc with a paid licenseCode without redeeming code in same batch
  await assertFails(
    aliceDb.collection('users').doc(ALICE_UID).set(makeUserProfile(ALICE_UID, ALICE_EMAIL, codeId))
  );

  // Alice cannot redeem code without creating user doc in same batch
  await assertFails(
    aliceDb.collection('activation_codes').doc(codeId).update({
      status: 'used',
      usedByUid: ALICE_UID,
      usedByEmail: ALICE_EMAIL,
      usedByBusinessName: 'Dapur Bu Alice',
      usedAt: pastDate(),
    })
  );

  // Atomic batch: create users/{ALICE_UID} + update activation_codes/{codeId} -> used
  const batch = aliceDb.batch();
  batch.set(
    aliceDb.collection('users').doc(ALICE_UID),
    makeUserProfile(ALICE_UID, ALICE_EMAIL, codeId, 'device-alice-1')
  );
  batch.update(aliceDb.collection('activation_codes').doc(codeId), {
    status: 'used',
    usedByUid: ALICE_UID,
    usedByEmail: ALICE_EMAIL,
    usedByBusinessName: 'Dapur Bu Alice',
    usedAt: pastDate(),
  });
  await assertSucceeds(batch.commit());

  // Alice can read her own used code; Bob CANNOT read Alice's used code (PII protection)
  await assertSucceeds(aliceDb.collection('activation_codes').doc(codeId).get());
  await assertFails(bobDb.collection('activation_codes').doc(codeId).get());

  // Bob CANNOT reuse the already-used code (terminal lock)
  const bobBatch = bobDb.batch();
  bobBatch.set(
    bobDb.collection('users').doc(BOB_UID),
    makeUserProfile(BOB_UID, BOB_EMAIL, codeId, 'device-bob-1')
  );
  bobBatch.update(bobDb.collection('activation_codes').doc(codeId), {
    status: 'used',
    usedByUid: BOB_UID,
    usedByEmail: BOB_EMAIL,
    usedByBusinessName: 'Kedai Bob',
    usedAt: pastDate(),
  });
  await assertFails(bobBatch.commit());
});

// === 4. SINGLE DEVICE LOCK & ADMIN RESET ===
test('single device lock blocks buyer from overwriting bound deviceId, allows admin reset, then allows buyer re-bind', async () => {
  const aDb = adminDb();
  const aliceDb = buyerDb(ALICE_UID, ALICE_EMAIL);
  const bobDb = buyerDb(BOB_UID, BOB_EMAIL);
  const codeId = 'APP-LOCK-2222';

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection('activation_codes').doc(codeId).set({
      status: 'used',
      createdByUid: ADMIN_UID,
      createdAt: pastDate(),
      usedByUid: ALICE_UID,
      usedByEmail: ALICE_EMAIL,
      usedByBusinessName: 'Dapur Bu Alice',
      usedAt: pastDate(),
    });
    await db.collection('users').doc(ALICE_UID).set(
      makeUserProfile(ALICE_UID, ALICE_EMAIL, codeId, 'device-alice-1')
    );
  });

  // Buyer CANNOT overwrite registeredDeviceId when already bound
  await assertFails(
    aliceDb.collection('users').doc(ALICE_UID).update({
      registeredDeviceId: 'device-alice-2',
      updatedAt: pastDate(),
    })
  );

  // Buyer CANNOT self-escalate licenseCode or active
  await assertFails(
    aliceDb.collection('users').doc(ALICE_UID).update({
      licenseCode: 'ADMIN-OWNER',
      updatedAt: pastDate(),
    })
  );

  // Buyer CAN update business profile fields
  await assertSucceeds(
    aliceDb.collection('users').doc(ALICE_UID).update({
      businessName: 'Dapur Bu Alice Baru',
      tagline: 'Kue Basah Segar',
      iconKey: 'chef_hat',
      colorKey: 'warm_orange',
      updatedAt: pastDate(),
    })
  );

  // Bob CANNOT read or update Alice's user doc or list users
  await assertFails(bobDb.collection('users').doc(ALICE_UID).get());
  await assertFails(bobDb.collection('users').get());

  // Admin CAN list users (matches AuthLicenseRepository.observeAllUsers) and reset registeredDeviceId
  await assertSucceeds(aDb.collection('users').orderBy('createdAt', 'desc').get());
  await assertSucceeds(
    aDb.collection('users').doc(ALICE_UID).update({
      registeredDeviceId: '',
      updatedAt: pastDate(),
    })
  );

  // Now Alice CAN auto-bind a new device once registeredDeviceId == ''
  await assertSucceeds(
    aliceDb.collection('users').doc(ALICE_UID).update({
      registeredDeviceId: 'device-alice-new-phone',
      updatedAt: pastDate(),
    })
  );

  // And after re-binding, Alice CANNOT overwrite it again
  await assertFails(
    aliceDb.collection('users').doc(ALICE_UID).update({
      registeredDeviceId: 'device-alice-third-phone',
      updatedAt: pastDate(),
    })
  );
});

// === 5. ADMIN SELF-BOOTSTRAP ===
test('verified admin can self-bootstrap user profile with ADMIN-OWNER license', async () => {
  const aDb = adminDb();
  await assertSucceeds(
    aDb.collection('users').doc(ADMIN_UID).set(
      makeUserProfile(ADMIN_UID, ADMIN_EMAIL, 'ADMIN-OWNER', 'admin-device-1')
    )
  );

  // Buyer cannot use ADMIN-OWNER shortcut
  const aliceDb = buyerDb(ALICE_UID, ALICE_EMAIL);
  await assertFails(
    aliceDb.collection('users').doc(ALICE_UID).set(
      makeUserProfile(ALICE_UID, ALICE_EMAIL, 'ADMIN-OWNER', 'alice-device-1')
    )
  );
});

// === 6. PER-ACCOUNT DATA ISOLATION (MENUS, STALLS, PRICES, DEPOSITS, ITEMS, PAYMENTS) ===
test('user-scoped operational collections allow owner CRUD with validation and deny cross-user access', async () => {
  const aliceDb = buyerDb(ALICE_UID, ALICE_EMAIL);
  const bobDb = buyerDb(BOB_UID, BOB_EMAIL);
  const now = pastDate();

  // Menu CRUD
  const menuRef = aliceDb.collection('users').doc(ALICE_UID).collection('menus').doc('menu_1');
  await assertSucceeds(
    menuRef.set({
      localId: 1,
      name: 'Risol Mayo',
      hpp: 2000,
      price: 3500,
      unit: 'pcs',
      photoUri: 'sample://risol_mayo',
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Shadow field rejected
  await assertFails(
    aliceDb.collection('users').doc(ALICE_UID).collection('menus').doc('menu_2').set({
      localId: 2,
      name: 'Donat',
      hpp: 2000,
      price: 5000,
      unit: 'pcs',
      active: true,
      isAdmin: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Owner update succeeds; immutable localId modification denied
  await assertSucceeds(menuRef.update({ price: 4000, updatedAt: pastDate() }));
  await assertFails(menuRef.update({ localId: 99, updatedAt: pastDate() }));

  // Cross-user read/write denied
  await assertFails(bobDb.collection('users').doc(ALICE_UID).collection('menus').doc('menu_1').get());
  await assertFails(bobDb.collection('users').doc(ALICE_UID).collection('menus').get());
  await assertFails(bobDb.collection('users').doc(ALICE_UID).collection('menus').doc('menu_1').delete());

  // Stall + Stall Price + Deposit + DepositItem + Payment (with commission & phone fields)
  const stallRef = aliceDb.collection('users').doc(ALICE_UID).collection('stalls').doc('stall_1');
  await assertSucceeds(
    stallRef.set({
      localId: 1,
      name: 'Lapak Pasar Pagi',
      address: 'Blok B',
      phone: '081234567890',
      notes: 'Pagi',
      commissionPerItem: 2000,
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Oversized phone rejected
  await assertFails(
    stallRef.update({
      phone: '0'.repeat(45),
      updatedAt: pastDate(),
    })
  );

  // Negative commission rejected
  await assertFails(
    stallRef.update({
      commissionPerItem: -500,
      updatedAt: pastDate(),
    })
  );

  const priceRef = aliceDb.collection('users').doc(ALICE_UID).collection('stall_prices').doc('sp_1_1');
  await assertSucceeds(
    priceRef.set({
      localId: 1001,
      stallId: 1,
      menuId: 1,
      price: 8000,
      customCommission: 1500,
      createdAt: now,
      updatedAt: now,
    })
  );

  const depositRef = aliceDb.collection('users').doc(ALICE_UID).collection('deposits').doc('dep_1');
  await assertSucceeds(
    depositRef.set({
      localId: 1,
      stallId: 1,
      stallName: 'Lapak Pasar Pagi',
      date: '2026-11-21',
      notes: '',
      holiday: false,
      createdAtMillis: Date.now(),
      createdAt: now,
      updatedAt: now,
    })
  );

  const itemRef = aliceDb.collection('users').doc(ALICE_UID).collection('deposit_items').doc('item_1');
  await assertSucceeds(
    itemRef.set({
      localId: 1,
      depositId: 1,
      menuId: 1,
      menuName: 'Risol Mayo',
      unit: 'pcs',
      priceSnapshot: 8000,
      consumerPriceSnapshot: 10000,
      commissionSnapshot: 2000,
      quantitySent: 20,
      quantitySold: 0,
      recordedSale: false,
      damagedQty: 0,
      resaleableQty: 0,
      selfConsumedQty: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Sold > Sent rejected
  await assertFails(
    itemRef.update({
      quantitySold: 25,
      recordedSale: true,
      updatedAt: pastDate(),
    })
  );

  // Sold <= Sent accepted
  await assertSucceeds(
    itemRef.update({
      quantitySold: 18,
      recordedSale: true,
      updatedAt: pastDate(),
    })
  );

  const payRef = aliceDb.collection('users').doc(ALICE_UID).collection('payments').doc('pay_1');
  await assertSucceeds(
    payRef.set({
      localId: 1,
      depositId: 1,
      amountPaid: 72000,
      paymentDate: '2026-11-21',
      paymentMethod: 'Tunai',
      notes: 'Lunas',
      createdAtMillis: Date.now(),
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot list Alice's deposits or payments
  await assertFails(bobDb.collection('users').doc(ALICE_UID).collection('deposits').get());
  await assertFails(bobDb.collection('users').doc(ALICE_UID).collection('payments').get());

  // Owner can list & delete (matches Kotlin queries)
  await assertSucceeds(aliceDb.collection('users').doc(ALICE_UID).collection('deposits').get());
  await assertSucceeds(
    aliceDb.collection('users').doc(ALICE_UID).collection('deposit_items').where('depositId', '==', 1).get()
  );
  await assertSucceeds(
    aliceDb.collection('users').doc(ALICE_UID).collection('payments').where('depositId', '==', 1).get()
  );
  await assertSucceeds(payRef.delete());

  // Expense CRUD + validation
  const expRef = aliceDb.collection('users').doc(ALICE_UID).collection('expenses').doc('exp_1');
  await assertSucceeds(
    expRef.set({
      localId: 1,
      title: 'Beli Minyak Goreng 5L',
      category: 'MODAL',
      amount: 95000,
      date: '2026-11-27',
      notes: 'Belanja pagi',
      createdAtMillis: Date.now(),
      createdAt: now,
      updatedAt: now,
    })
  );

  // Invalid category rejected
  await assertFails(
    aliceDb.collection('users').doc(ALICE_UID).collection('expenses').doc('exp_bad').set({
      localId: 2,
      title: 'Biaya Lain',
      category: 'LAINNYA',
      amount: 10000,
      date: '2026-11-27',
      notes: '',
      createdAtMillis: Date.now(),
      createdAt: now,
      updatedAt: now,
    })
  );

  // Cross-user read/write denied on expenses
  await assertFails(bobDb.collection('users').doc(ALICE_UID).collection('expenses').get());
  await assertFails(bobDb.collection('users').doc(ALICE_UID).collection('expenses').doc('exp_1').delete());

  // Owner list and delete succeed
  await assertSucceeds(aliceDb.collection('users').doc(ALICE_UID).collection('expenses').get());
  await assertSucceeds(expRef.delete());
});

