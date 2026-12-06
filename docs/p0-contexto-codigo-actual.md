# Contexto exacto P0
Rama codex/kiani-interfaz-ia; reglas restauradas en 4e9250076b52e6d2a9b9950d5a64ca3ca8a4baac. Run 47678141990: 30/32, fallaron 25 Clients cannot read or grant their own trusted eligibility y 27 Revocation and expiry override stale Google minor authorization and preserve UID isolation; lectura de autorización revertida. Run 47677691022: 11 Android y 32 Firebase aprobadas.

## firestore.rules
Blob b618df5caccd1fcf029d1e0be462f98fe35c6b9c
```
rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {

    // Global default-deny safety net
    match /{document=**} {
      allow read, write: if false;
    }

    // Declared consent evidence is not a trusted age or guardianship attestation.
    match /electronicConsents/{userId} {
      allow get: if isOwner(userId);
      allow create: if isOwner(userId) &&
        incoming().keys().hasAll(['role', 'version', 'acceptedAt', 'revoked']) &&
        incoming().keys().hasOnly(['role', 'version', 'acceptedAt', 'revoked']) &&
        incoming().role in ['adult_self', 'guardian_declared'] &&
        incoming().version == 'consent-v1' &&
        incoming().acceptedAt == request.time &&
        incoming().revoked == false;
      allow update: if isOwner(userId) &&
        existing().revoked == false &&
        incoming().diff(existing()).affectedKeys().hasOnly(['revoked', 'revokedAt']) &&
        incoming().revoked == true && incoming().revokedAt == request.time;
      allow list, delete: if false;
    }

    // Minimal synchronized enrollment: no age, name, progress or privileged entitlement.
    match /basicEnrollments/{userId} {
      allow get: if isOwner(userId);
      allow create: if isOwner(userId) &&
        incoming().keys().hasOnly(['grade', 'createdAt']) &&
        incoming().keys().hasAll(['grade', 'createdAt']) &&
        incoming().grade in ['primaria', 'secundaria', 'decimo', 'undecimo', 'tecnico', 'universitario', 'posgrado', 'autodidacta', 'otro'] &&
        incoming().createdAt == request.time &&
        get(/databases/$(database)/documents/electronicConsents/$(userId)).data.revoked == false &&
        (!exists(/databases/$(database)/documents/registrationAuthorizations/$(userId)) || !processingSuspended(userId));
      allow delete: if isOwner(userId);
      allow update, list: if false;
    }

    // --- GLOBAL PRIMITIVE HELPERS ---
    function isSignedIn() {
      return request.auth != null &&
             request.auth.token.get('firebase', {}).get('sign_in_provider', '') == 'google.com';
    }

    function isOwner(userId) {
      return isSignedIn() && request.auth.uid == userId;
    }

    function processingSuspended(userId) {
      let path = /databases/$(database)/documents/registrationAuthorizations/$(userId);
      return get(path).data.get('sequence', null) != null &&
             !get(path).data.keys().hasAny(['ageBand']) || consentRevoked(userId);
    }

    function consentRevoked(userId) {
      let path = /databases/$(database)/documents/electronicConsents/$(userId);
      return exists(path) && get(path).data.revoked == true;
    }

    function canWriteStudentData(userId) {
      let path = /databases/$(database)/documents/users/$(userId);
      return isOwner(userId) && exists(path) && get(path).data.userId == userId &&
             get(path).data.onboardingCompleted == true && !processingSuspended(userId);
    }

    function canWriteTutorHistory(userId) {
      return canWriteStudentData(userId) &&
             get(/databases/$(database)/documents/users/$(userId)).data.age >= 18 &&
             request.auth.token.get('kiani_adult_ai_qa', false) == true &&
             hasRegistrationAuthorization(get(/databases/$(database)/documents/users/$(userId)).data);
    }

    function isValidId(id) {
      return id is string && id.size() >= 1 && id.size() <= 128 && id.matches('^[a-zA-Z0-9_\\-]+$');
    }

    function incoming() {
      return request.resource.data;
    }

    function existing() {
      return resource.data;
    }

    function isValidTimestamp(ts) {
      return ts is timestamp && ts <= request.time;
    }

    function isBoundedStringList(val, maxSize) {
      return val is list && val.size() <= maxSize && (val.size() == 0 || val[0] is string);
    }

    function isBoundedIntList(val, maxSize) {
      return val is list && val.size() <= maxSize && (val.size() == 0 || val[0] is int);
    }

    function isBoundedString(value, maxSize) {
      return value is string && value.size() <= maxSize;
    }

    function isBoundedMap(value, maxSize) {
      return value is map && value.size() <= maxSize;
    }

    function isIntInRange(value, minValue, maxValue) {
      return value is int && value >= minValue && value <= maxValue;
    }

    // --- ENTITY VALIDATION HELPERS ---

    function isSafeNickname(value) {
      return value is string &&
             value.matches("^[\\p{L}\\p{M}][\\p{L}\\p{M}0-9 _'-]{1,35}$") &&
             !value.matches(".*[0-9]([ _'-]*[0-9]){5}.*");
    }

    function hasRegistrationAuthorization(data) {
      // Only the trusted issuer integration can write this document. Default-deny also prevents client reads.
      let approval = get(/databases/$(database)/documents/registrationAuthorizations/$(request.auth.uid)).data;
      return approval != null && approval.expiresAt is timestamp && approval.expiresAt > request.time &&
             (data.age >= 18
               ? approval.ageBand == 'adult'
               : approval.ageBand == 'minor' &&
                 request.auth.token.get('kiani_minor_registration_authorized', false) == true);
    }

    function isAllowedRegistrationUpdate(next, prev) {
      return (!prev.onboardingCompleted ||
              (next.onboardingCompleted && (next.age < 18 || prev.age >= 18))) &&
             (next.nickname == prev.nickname || isSafeNickname(next.nickname)) &&
             ((prev.onboardingCompleted && next.age == prev.age) || hasRegistrationAuthorization(next));
    }

    function isValidStudentProfile(data, userId) {
      return data.userId == userId &&
             data.nickname is string && data.nickname.size() >= 1 && data.nickname.size() <= 40 &&
             data.age is int && data.age >= 10 && data.age <= 120 &&
             data.gender in ['femenino', 'masculino', 'no_binario', 'prefiero_no_responder'] &&
             data.grade in ['primaria', 'secundaria', 'decimo', 'undecimo', 'tecnico', 'universitario', 'posgrado', 'autodidacta', 'otro'] &&
             data.onboardingCompleted is bool &&
             data.testCompleted is bool &&
             isBoundedString(data.get('primaryApproach', ''), 40) &&
             isBoundedStringList(data.get('secondaryApproaches', []), 8) &&
             isBoundedMap(data.get('approachScores', {}), 12) &&
             isBoundedStringList(data.get('strengths', []), 10) &&
             isBoundedStringList(data.get('strategies', []), 10) &&
             isBoundedString(data.get('profileExplanation', ''), 1500) &&
             isIntInRange(data.get('confidencePercent', 0), 0, 100) &&
             isBoundedString(data.get('evolutionNotice', ''), 500) &&
             data.xp is int && data.xp >= 0 && data.xp <= 10000000 &&
             data.level is int && data.level >= 1 && data.level <= 500 &&
             data.eduCoins is int && data.eduCoins >= 0 && data.eduCoins <= 10000000 &&
             data.streakDays is int && data.streakDays >= 0 && data.streakDays <= 10000 &&
             isIntInRange(data.get('longestStreak', 0), 0, 10000) &&
             isIntInRange(data.get('streakProtectors', 0), 0, 100) &&
             isIntInRange(data.get('xpMultiplierRemaining', 0), 0, 100) &&
             isIntInRange(data.get('extraHints', 0), 0, 500) &&
             isIntInRange(data.get('dailyGoalLessons', 1), 1, 20) &&
             isIntInRange(data.get('dailyLessonsCompleted', 0), 0, 100) &&
             isBoundedString(data.get('lastActiveDate', ''), 20) &&
             isBoundedStringList(data.get('activeDates', []), 366) &&
             data.passingGrade is number && data.passingGrade >= 1.0 && data.passingGrade <= 5.0 &&
             isBoundedStringList(data.get('unlockedBadges', []), 50) &&
             isBoundedString(data.get('completedMissionsDate', ''), 20) &&
             isBoundedStringList(data.get('completedMissionIds', []), 20) &&
             isBoundedIntList(data.get('claimedStreakMilestones', []), 20) &&
             isBoundedMap(data.get('strategyEvidenceScores', {}), 20) &&
             isBoundedMap(data.get('subjectStrategyMap', {}), 25) &&
             isBoundedString(data.get('stagnationAlertTopicId', ''), 128);
    }

    function isValidGamificationDelta(next, prev) {
      return next.streakDays <= prev.streakDays + 1 &&
             next.xp >= prev.xp &&
             next.xp - prev.xp <= 500 &&
             next.get('extraHints', 0) <= prev.get('extraHints', 0) &&
             next.get('xpMultiplierRemaining', 0) <= prev.get('xpMultiplierRemaining', 0) &&
             next.get('streakProtectors', 0) <= prev.get('streakProtectors', 0);
    }

    function isAllowedProfileAction(diffKeys, next, prev) {
      return diffKeys.hasOnly(['nickname', 'age', 'gender', 'grade', 'onboardingCompleted', 'dailyGoalLessons', 'passingGrade', 'updatedAt']) ||
             diffKeys.hasOnly(['testCompleted', 'primaryApproach', 'secondaryApproaches', 'approachScores', 'strengths', 'strategies', 'profileExplanation', 'confidencePercent', 'evolutionNotice', 'strategyEvidenceScores', 'subjectStrategyMap', 'stagnationAlertTopicId', 'updatedAt']) ||
             (diffKeys.hasOnly(['xp', 'level', 'streakDays', 'longestStreak', 'streakProtectors', 'xpMultiplierRemaining', 'extraHints', 'dailyLessonsCompleted', 'lastActiveDate', 'activeDates', 'unlockedBadges', 'completedMissionsDate', 'completedMissionIds', 'claimedStreakMilestones', 'evolutionNotice', 'primaryApproach', 'secondaryApproaches', 'approachScores', 'strategyEvidenceScores', 'subjectStrategyMap', 'stagnationAlertTopicId', 'updatedAt']) &&
              isValidGamificationDelta(next, prev));
    }

    function isValidVirtualPet(data, userId) {
      return data.userId == userId &&
             data.name is string && data.name.size() >= 1 && data.name.size() <= 30 &&
             data.hatched is bool &&
             data.stage in ['huevo', 'bebe', 'infancia', 'adolescencia', 'adultez'] &&
             (!('emotionalState' in data) || (data.emotionalState is string && data.emotionalState.size() <= 40)) &&
             data.food is int && data.food >= 0 && data.food <= 100 &&
             data.happiness is int && data.happiness >= 0 && data.happiness <= 100 &&
             data.energy is int && data.energy >= 0 && data.energy <= 100 &&
             data.hygiene is int && data.hygiene >= 0 && data.hygiene <= 100 &&
             data.fitness is int && data.fitness >= 0 && data.fitness <= 100 &&
             data.education is int && data.education >= 0 && data.education <= 100 &&
             data.rest is int && data.rest >= 0 && data.rest <= 100 &&
             data.affection is int && data.affection >= 0 && data.affection <= 100 &&
             (!('intelligence' in data) || (data.intelligence is int && data.intelligence >= 0 && data.intelligence <= 1000)) &&
             (!('strength' in data) || (data.strength is int && data.strength >= 0 && data.strength <= 1000)) &&
             (!('creativity' in data) || (data.creativity is int && data.creativity >= 0 && data.creativity <= 1000)) &&
             (!('agility' in data) || (data.agility is int && data.agility >= 0 && data.agility <= 1000)) &&
             (!('curiosity' in data) || (data.curiosity is int && data.curiosity >= 0 && data.curiosity <= 1000)) &&
             data.petXp is int && data.petXp >= 0 && data.petXp <= 10000000 &&
             (!('giftCount' in data) || (data.giftCount is int && data.giftCount >= 0 && data.giftCount <= 100000)) &&
             (!('lastVisitEpochMs' in data) || (data.lastVisitEpochMs is int && data.lastVisitEpochMs >= 0)) &&
             (!('equippedSkin' in data) || (data.equippedSkin is string && data.equippedSkin.size() <= 60)) &&
             (!('equippedOutfit' in data) || (data.equippedOutfit is string && data.equippedOutfit.size() <= 60)) &&
             (!('equippedAccessory' in data) || (data.equippedAccessory is string && data.equippedAccessory.size() <= 60)) &&
             (!('equippedDecor' in data) || (data.equippedDecor is string && data.equippedDecor.size() <= 60)) &&
             (!('houseExpanded' in data) || data.houseExpanded is bool) &&
             (!('unlockedAnimations' in data) || isBoundedStringList(data.unlockedAnimations, 30)) &&
             (!('lastDialogue' in data) || (data.lastDialogue is string && data.lastDialogue.size() <= 600)) &&
             (!('memories' in data) || isBoundedStringList(data.memories, 30));
    }

    function isValidLearningTopic(data, userId) {
      return data.userId == userId &&
             data.title is string && data.title.size() >= 1 && data.title.size() <= 120 &&
             data.subject is string && data.subject.size() >= 1 && data.subject.size() <= 60 &&
             (!('summary' in data) || (data.summary is string && data.summary.size() <= 600)) &&
             data.masteryStatus in ['no_estudiado', 'en_aprendizaje', 'comprendido', 'dominado', 'necesita_repaso'] &&
             (!('recommendedApproach' in data) || (data.recommendedApproach is string && data.recommendedApproach.size() <= 40)) &&
             data.totalLessons is int && data.totalLessons >= 1 && data.totalLessons <= 10 &&
             data.completedLessons is int && data.completedLessons >= 0 && data.completedLessons <= 10 &&
             (!('lessonTitles' in data) || isBoundedStringList(data.lessonTitles, 10)) &&
             (!('bestGrade' in data) || (data.bestGrade is number && data.bestGrade >= 0.0 && data.bestGrade <= 5.0)) &&
             (!('averageGrade' in data) || (data.averageGrade is number && data.averageGrade >= 0.0 && data.averageGrade <= 5.0)) &&
             (!('attemptsCount' in data) || (data.attemptsCount is int && data.attemptsCount >= 0 && data.attemptsCount <= 10000)) &&
             data.difficultyLevel is int && data.difficultyLevel >= 1 && data.difficultyLevel <= 5 &&
             (!('reviewIntervalDays' in data) || (data.reviewIntervalDays is int && data.reviewIntervalDays >= 0 && data.reviewIntervalDays <= 180)) &&
             (!('nextReviewEpochMs' in data) || (data.nextReviewEpochMs is int && data.nextReviewEpochMs >= 0)) &&
             (!('firstLessonBonusClaimed' in data) || data.firstLessonBonusClaimed is bool) &&
             (!('topicCompletionBonusClaimed' in data) || data.topicCompletionBonusClaimed is bool);
    }

    function isValidEvaluationRecord(data, userId) {
      return data.userId == userId &&
             data.topicId is string && data.topicId.size() >= 1 && data.topicId.size() <= 128 &&
             data.topicTitle is string && data.topicTitle.size() >= 1 && data.topicTitle.size() <= 120 &&
             (!('subject' in data) || (data.subject is string && data.subject.size() <= 60)) &&
             data.evaluationType in ['quiz_leccion', 'examen_tema', 'acumulativo', 'examen_sorpresa', 'semanal', 'repaso_espaciado', 'minijuego', 'minitest_adaptativo'] &&
             (!('approachUsed' in data) || (data.approachUsed is string && data.approachUsed.size() <= 40)) &&
             (!('strategyUsed' in data) || (data.strategyUsed is string && data.strategyUsed.size() <= 45)) &&
             data.grade is number && data.grade >= 0.0 && data.grade <= 5.0 &&
             data.passed is bool &&
             data.correctCount is int && data.correctCount >= 0 && data.correctCount <= 100 &&
             data.totalCount is int && data.totalCount >= 1 && data.totalCount <= 100 &&
             (!('hintsUsed' in data) || (data.hintsUsed is int && data.hintsUsed >= 0 && data.hintsUsed <= 50)) &&
             (!('miniTestReevaluation' in data) || data.miniTestReevaluation is bool) &&
             (!('aiFeedback' in data) || (data.aiFeedback is string && data.aiFeedback.size() <= 1200)) &&
             (!('weakConcepts' in data) || isBoundedStringList(data.weakConcepts, 10));
    }

    function isValidCoinTransaction(data, userId, txId) {
      return data.userId == userId &&
             data.txType in ['earn', 'spend'] &&
             data.amount is int && data.amount >= 1 && data.amount <= 2500 &&
             data.reason is string && data.reason.size() >= 1 && data.reason.size() <= 140 &&
             data.referenceKey is string && data.referenceKey == txId && data.referenceKey.size() >= 1 && data.referenceKey.size() <= 140 &&
             data.balanceAfter is int && data.balanceAfter >= 0 && data.balanceAfter <= 10000000;
    }

    function isValidInventoryItem(data, userId) {
      return data.userId == userId &&
             data.catalogId is string && data.catalogId.size() >= 1 && data.catalogId.size() <= 60 &&
             data.name is string && data.name.size() >= 1 && data.name.size() <= 80 &&
             data.category in ['comida', 'regalo', 'juguete', 'escolar', 'deporte', 'decoracion', 'ropa', 'accesorio', 'skin', 'vivienda', 'ventaja'] &&
             data.quantity is int && data.quantity >= 0 && data.quantity <= 999 &&
             data.equipped is bool;
    }

    function isValidTutorMessage(data, userId) {
      return data.userId == userId &&
             data.sender == 'user' &&
             data.text is string && data.text.size() >= 1 && data.text.size() <= 4000 &&
             (!('topicContext' in data) || (data.topicContext is string && data.topicContext.size() <= 120));
    }

    // Canonical classic catalog. The emulator test checks parity with ShopCatalog.kt.
    function koinOffer(id) {
      return {
        'fruta_lulo': [5, 'comida', true],
        'comida_completa': [15, 'comida', true],
        'juguete_basico': [40, 'juguete', false],
        'material_escolar': [50, 'escolar', false],
        'accesorio_deportivo': [80, 'deporte', false],
        'decoracion_habitacion': [100, 'decoracion', false],
        'ropa_basica': [120, 'ropa', false],
        'accesorio_brote_mochi': [90, 'accesorio', false],
        'accesorio_gafas_estudio': [110, 'accesorio', false],
        'regalo_cajita_sorpresa': [30, 'regalo', true],
        'skin_especial': [350, 'skin', false],
        'skin_epica': [800, 'skin', false],
        'ampliacion_vivienda': [1500, 'vivienda', false],
        'skin_legendaria': [2000, 'skin', false],
        'ventaja_pistas': [15, 'ventaja', true],
        'ventaja_xp_2x': [75, 'ventaja', true],
        'ventaja_protector_racha': [100, 'ventaja', true],
        'ventaja_mision_especial': [100, 'ventaja', false],
        'ventaja_tema_interfaz': [250, 'ventaja', false],
        'ventaja_animacion_mascota': [300, 'ventaja', false]
      }.get(id, [0, '', false]);
    }

    function koinUser(uid) {
      return /databases/$(database)/documents/users/$(uid);
    }

    function koinReceipt(uid, id) {
      return /databases/$(database)/documents/users/$(uid)/transactions/$(id);
    }

    function koinStock(uid, item) {
      return /databases/$(database)/documents/users/$(uid)/inventory/$(item);
    }

    function verifiedStock(uid, item, category) {
      let stock = getAfter(koinStock(uid, item)).data;
      return stock.get('koinVerified', false) == true && stock.userId == uid &&
             stock.catalogId == item && stock.category == category && stock.quantity > 0;
    }

    function validKoinDebit(uid, id, receipt) {
      let before = get(koinUser(uid)).data;
      let after = getAfter(koinUser(uid)).data;
      let offer = koinOffer(receipt.catalogId);
      let path = koinStock(uid, receipt.catalogId);
      let stock = getAfter(path).data;
      let prior = exists(path) ? get(path).data.quantity : 0;
      return before.get('koinPolicy', 0) == 1 && after.lastKoinReceipt == id &&
             before.get('lastKoinReceipt', '') != id &&
             receipt.amount == offer[0] && offer[0] > 0 &&
             before.eduCoins >= offer[0] && after.eduCoins == before.eduCoins - offer[0] &&
             receipt.balanceAfter == after.eduCoins &&
             (offer[2]
                ? id.matches('^koin_buy_' + receipt.catalogId + '_[a-f0-9]{32}$')
                : id == 'koin_buy_' + receipt.catalogId && prior == 0) &&
             (!exists(path) || get(path).data.get('koinVerified', false) == true) &&
             stock.koinVerified == true && stock.userId == uid &&
             stock.catalogId == receipt.catalogId && stock.category == offer[1] &&
             stock.quantity == prior + 1;
    }

    function freshKoinPurchase(uid, after) {
      let id = after.get('lastKoinReceipt', '');
      let path = koinReceipt(uid, id);
      return isValidId(id) && !exists(path) && existsAfter(path);
    }

    function paidStock(uid, itemId) {
      let profile = getAfter(koinUser(uid)).data;
      return freshKoinPurchase(uid, profile) &&
             getAfter(koinReceipt(uid, profile.lastKoinReceipt)).data.catalogId == itemId;
    }

    function paymentPerk(before, after, item, field, perk, cap) {
      let old = before.get(field, 0);
      let next = after.get(field, 0);
      return item == perk ? next == (old + 3 > cap ? cap : old + 3) : next == old;
    }

    function isKoinPurchaseProfile(uid, before, after, keys) {
      // A receipt may accompany only its own debit and the catalog-defined perk.
      return keys.hasOnly(['eduCoins', 'lastKoinReceipt', 'extraHints',
                           'xpMultiplierRemaining', 'streakProtectors', 'updatedAt']) &&
             keys.hasAll(['eduCoins', 'lastKoinReceipt']) &&
             freshKoinPurchase(uid, after) &&
             paymentPerks(before, after, getAfter(koinReceipt(uid, after.lastKoinReceipt)).data.catalogId);
    }

    function paymentPerks(before, after, item) {
      return paymentPerk(before, after, item, 'extraHints', 'ventaja_pistas', 500) &&
             paymentPerk(before, after, item, 'xpMultiplierRemaining', 'ventaja_xp_2x', 100) &&
             (item == 'ventaja_protector_racha'
                ? after.get('streakProtectors', 0) == (before.get('streakProtectors', 0) >= 100
                    ? 100 : before.get('streakProtectors', 0) + 1)
                : after.get('streakProtectors', 0) == before.get('streakProtectors', 0));
    }

    function appearanceAuthorized(uid, before, after) {
      return appearanceSlot(uid, before, after, 'equippedSkin', 'skin', 'skin_default') &&
             appearanceSlot(uid, before, after, 'equippedOutfit', 'ropa', '') &&
             appearanceSlot(uid, before, after, 'equippedAccessory', 'accesorio', '') &&
             appearanceSlot(uid, before, after, 'equippedDecor', 'decoracion', '') &&
             (after.get('houseExpanded', false) == before.get('houseExpanded', false) ||
                 verifiedStock(uid, 'ampliacion_vivienda', 'vivienda')) &&
             (after.get('unlockedAnimations', ['saludo']) == before.get('unlockedAnimations', ['saludo']) ||
                 (after.get('unlockedAnimations', []).toSet() == before.get('unlockedAnimations', ['saludo']).toSet().union(['baile_estelar'].toSet()) &&
                    verifiedStock(uid, 'ventaja_animacion_mascota', 'ventaja')));
    }

    function appearanceSlot(uid, before, after, field, category, defaultId) {
      let id = after.get(field, defaultId);
      return id == before.get(field, defaultId) || id == defaultId || verifiedStock(uid, id, category);
    }

    // --- USER PROFILE & NESTED SUBCOLLECTIONS ---

    match /users/{userId} {
      allow get: if isOwner(userId) && isValidId(userId);
      allow list: if false;

      allow create: if isOwner(userId) &&
                       isValidId(userId) &&
                       incoming().keys().hasOnly(['userId', 'nickname', 'age', 'gender', 'grade', 'onboardingCompleted', 'testCompleted', 'primaryApproach', 'secondaryApproaches', 'approachScores', 'strengths', 'strategies', 'profileExplanation', 'confidencePercent', 'evolutionNotice', 'xp', 'level', 'eduCoins', 'streakDays', 'longestStreak', 'streakProtectors', 'xpMultiplierRemaining', 'extraHints', 'dailyGoalLessons', 'dailyLessonsCompleted', 'lastActiveDate', 'activeDates', 'passingGrade', 'unlockedBadges', 'completedMissionsDate', 'completedMissionIds', 'claimedStreakMilestones', 'strategyEvidenceScores', 'subjectStrategyMap', 'stagnationAlertTopicId', 'createdAt', 'updatedAt', 'koinPolicy']) &&
                       incoming().eduCoins == 0 &&
                       incoming().get('koinPolicy', 0) == 1 &&
                       incoming().get('extraHints', 0) <= 2 &&
                       incoming().get('xpMultiplierRemaining', 0) == 0 &&
                       incoming().get('streakProtectors', 0) == 0 &&
                       incoming().xp == 0 &&
                       incoming().level == 1 &&
                       incoming().streakDays == 0 &&
                       isValidTimestamp(incoming().createdAt) &&
                       isValidTimestamp(incoming().updatedAt) &&
                       isSafeNickname(incoming().nickname) &&
                       !consentRevoked(userId) &&
                       hasRegistrationAuthorization(incoming()) &&
                       isValidStudentProfile(incoming(), userId);

      allow update: if isOwner(userId) &&
                       isValidId(userId) &&
                       !processingSuspended(userId) &&
                       request.resource.data.userId == resource.data.userId &&
                       request.resource.data.createdAt == resource.data.createdAt &&
                       isValidTimestamp(request.resource.data.updatedAt) &&
                       (existing().onboardingCompleted == true ||
                        incoming().diff(existing()).affectedKeys().hasOnly(['nickname', 'age', 'gender', 'grade', 'onboardingCompleted', 'updatedAt'])) &&
                       isAllowedProfileAction(incoming().diff(existing()).affectedKeys(), incoming(), existing()) &&
                       isAllowedRegistrationUpdate(incoming(), existing()) &&
                       isValidStudentProfile(request.resource.data, userId);

      allow update: if canWriteStudentData(userId) && isValidId(userId) &&
                       isValidTimestamp(incoming().updatedAt) &&
                       isKoinPurchaseProfile(userId, existing(), incoming(), incoming().diff(existing()).affectedKeys());

      allow delete: if false;

      // Virtual Pet subcollection
      match /pets/{petId} {
        allow get: if isOwner(userId) && isValidId(petId);
        allow list: if isOwner(userId);

        allow create: if canWriteStudentData(userId) &&
                         isValidId(petId) &&
                         incoming().keys().hasAll(['userId', 'name', 'hatched', 'stage', 'food', 'happiness', 'energy', 'hygiene', 'fitness', 'education', 'rest', 'affection', 'petXp', 'createdAt', 'updatedAt']) &&
                         incoming().keys().hasOnly(['userId', 'name', 'hatched', 'stage', 'emotionalState', 'food', 'happiness', 'energy', 'hygiene', 'fitness', 'education', 'rest', 'affection', 'intelligence', 'strength', 'creativity', 'agility', 'curiosity', 'petXp', 'giftCount', 'lastVisitEpochMs', 'equippedSkin', 'equippedOutfit', 'equippedAccessory', 'equippedDecor', 'houseExpanded', 'unlockedAnimations', 'lastDialogue', 'memories', 'createdAt', 'updatedAt']) &&
                         isValidTimestamp(incoming().createdAt) &&
                         isValidTimestamp(incoming().updatedAt) &&
                         isValidVirtualPet(incoming(), userId) &&
                         appearanceAuthorized(userId, {}, incoming());

        allow update: if canWriteStudentData(userId) &&
                         isValidId(petId) &&
                         isValidVirtualPet(incoming(), userId) &&
                         incoming().userId == existing().userId &&
                         incoming().createdAt == existing().createdAt &&
                         isValidTimestamp(incoming().updatedAt) && (
                           // Action 1: Hatch or rename pet
                           incoming().diff(existing()).affectedKeys().hasOnly(['name', 'hatched', 'stage', 'emotionalState', 'lastVisitEpochMs', 'lastDialogue', 'memories', 'updatedAt']) ||
                           // Action 2: Care, train, gift, evolve, gentle absence recovery & dialogue
                           incoming().diff(existing()).affectedKeys().hasOnly(['stage', 'emotionalState', 'food', 'happiness', 'energy', 'hygiene', 'fitness', 'education', 'rest', 'affection', 'intelligence', 'strength', 'creativity', 'agility', 'curiosity', 'petXp', 'giftCount', 'lastVisitEpochMs', 'lastDialogue', 'memories', 'updatedAt']) ||
                           // Action 3: Customize appearance, accessories, house & animations
                           incoming().diff(existing()).affectedKeys().hasOnly(['equippedSkin', 'equippedOutfit', 'equippedAccessory', 'equippedDecor', 'houseExpanded', 'unlockedAnimations', 'emotionalState', 'happiness', 'affection', 'updatedAt']) && appearanceAuthorized(userId, existing(), incoming())
                         );

        allow delete: if isOwner(userId) && isValidId(petId);
      }

      // Learning Topics subcollection
      match /topics/{topicId} {
        allow get: if isOwner(userId) && isValidId(topicId);
        allow list: if isOwner(userId);

        allow create: if canWriteStudentData(userId) &&
                         isValidId(topicId) &&
                         incoming().keys().hasAll(['userId', 'title', 'subject', 'masteryStatus', 'totalLessons', 'completedLessons', 'difficultyLevel', 'createdAt', 'updatedAt']) &&
                         incoming().keys().hasOnly(['userId', 'title', 'subject', 'summary', 'masteryStatus', 'recommendedApproach', 'totalLessons', 'completedLessons', 'lessonTitles', 'bestGrade', 'averageGrade', 'attemptsCount', 'difficultyLevel', 'reviewIntervalDays', 'nextReviewEpochMs', 'firstLessonBonusClaimed', 'topicCompletionBonusClaimed', 'createdAt', 'updatedAt']) &&
                         isValidTimestamp(incoming().createdAt) &&
                         isValidTimestamp(incoming().updatedAt) &&
                         isValidLearningTopic(incoming(), userId);

        allow update: if canWriteStudentData(userId) &&
                         isValidId(topicId) &&
                         isValidLearningTopic(incoming(), userId) &&
                         incoming().userId == existing().userId &&
                         incoming().createdAt == existing().createdAt &&
                         isValidTimestamp(incoming().updatedAt) && (
                           // Action 1: Progress lessons, mastery, spaced repetition & bonus flags
                           incoming().diff(existing()).affectedKeys().hasOnly(['masteryStatus', 'recommendedApproach', 'completedLessons', 'bestGrade', 'averageGrade', 'attemptsCount', 'difficultyLevel', 'reviewIntervalDays', 'nextReviewEpochMs', 'firstLessonBonusClaimed', 'topicCompletionBonusClaimed', 'updatedAt']) ||
                           // Action 2: Refresh AI syllabus details
                           incoming().diff(existing()).affectedKeys().hasOnly(['summary', 'lessonTitles', 'totalLessons', 'recommendedApproach', 'updatedAt'])
                         );

        allow delete: if isOwner(userId) && isValidId(topicId);
      }

      // Immutable Academic Evaluations subcollection
      match /evaluations/{evalId} {
        allow get: if isOwner(userId) && isValidId(evalId);
        allow list: if isOwner(userId);

        allow create: if canWriteStudentData(userId) &&
                         isValidId(evalId) &&
                         incoming().keys().hasAll(['userId', 'topicId', 'topicTitle', 'evaluationType', 'grade', 'passed', 'correctCount', 'totalCount', 'createdAt']) &&
                         incoming().keys().hasOnly(['userId', 'topicId', 'topicTitle', 'subject', 'evaluationType', 'approachUsed', 'strategyUsed', 'grade', 'passed', 'correctCount', 'totalCount', 'hintsUsed', 'miniTestReevaluation', 'aiFeedback', 'weakConcepts', 'createdAt']) &&
                         isValidTimestamp(incoming().createdAt) &&
                         isValidEvaluationRecord(incoming(), userId);

        // Academic evaluations are immutable once recorded
        allow update: if false;
        allow delete: if isOwner(userId) && isValidId(evalId);
      }

      // Append-only EduCoins Transactions subcollection
      match /transactions/{txId} {
        allow get: if isOwner(userId) && isValidId(txId);
        allow list: if isOwner(userId);

        // Credits are issued by a trusted operator/service via Admin SDK.
        allow create: if canWriteStudentData(userId) && isValidId(txId) &&
                         incoming().keys().hasOnly(['userId', 'txType', 'amount', 'reason', 'referenceKey', 'balanceAfter', 'createdAt', 'catalogId', 'koinVerified']) &&
                         incoming().txType == 'spend' && incoming().koinVerified == true && incoming().catalogId is string &&
                         incoming().createdAt == request.time &&
                         isValidCoinTransaction(incoming(), userId, txId) &&
                         validKoinDebit(userId, txId, incoming());

        // Ledger records are immutable to prevent duplicate or tampered coin entries
        allow update: if false;
        allow delete: if false;
      }

      // Virtual Shop Inventory subcollection
      match /inventory/{itemId} {
        allow get: if isOwner(userId) && isValidId(itemId);
        allow list: if isOwner(userId);

        allow create: if canWriteStudentData(userId) && isValidId(itemId) &&
                         incoming().keys().hasOnly(['userId', 'catalogId', 'name', 'category', 'quantity', 'equipped', 'createdAt', 'updatedAt', 'koinVerified']) &&
                         incoming().catalogId == itemId && incoming().quantity == 1 &&
                         incoming().equipped == false && incoming().koinVerified == true &&
                         incoming().createdAt == request.time && incoming().updatedAt == request.time &&
                         isValidInventoryItem(incoming(), userId) && paidStock(userId, itemId);

        allow update: if canWriteStudentData(userId) && isValidId(itemId) &&
                         isValidInventoryItem(incoming(), userId) &&
                         existing().get('koinVerified', false) == true &&
                         incoming().catalogId == itemId &&
                         incoming().diff(existing()).affectedKeys().hasOnly(['quantity', 'equipped', 'updatedAt']) &&
                         isValidTimestamp(incoming().updatedAt) &&
                         (incoming().quantity == existing().quantity ||
                          (koinOffer(itemId)[2] && incoming().quantity == existing().quantity - 1) ||
                          (incoming().quantity == existing().quantity + 1 && paidStock(userId, itemId)));

        allow delete: if false;
      }

      // AI Tutor Chat History subcollection
      match /tutor_messages/{messageId} {
        allow get: if isOwner(userId) && isValidId(messageId);
        allow list: if isOwner(userId);

        allow create: if canWriteTutorHistory(userId) &&
                         isValidId(messageId) &&
                         incoming().keys().hasAll(['userId', 'sender', 'text', 'createdAt']) &&
                         incoming().keys().hasOnly(['userId', 'sender', 'text', 'topicContext', 'createdAt']) &&
                         isValidTimestamp(incoming().createdAt) &&
                         isValidTutorMessage(incoming(), userId);

        allow update: if false;
        allow delete: if isOwner(userId) && isValidId(messageId);
      }
    }
  }
}

```

## firestore.test.js
Blob 83c03e09a58e14c6f50ec4940b492af56a1e2933
```
const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");
const assert = require("node:assert/strict");
const firebase = require("firebase/compat/app").default;
require("firebase/compat/firestore");
const serverTimestamp = firebase.firestore.FieldValue.serverTimestamp;
const { creditReviewedStudy, rewardKey, reconcileReviewedWallet } = require("./tools/koins/credit-reviewed-study.cjs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_student_10";
const BOB_UID = "bob_student_11";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

test("canonical Firestore prices and quantities match the Android catalog", () => {
  const kotlin = fs.readFileSync(
    "app/src/main/java/com/example/data/model/ShopCatalog.kt", "utf8"
  );
  const offers = [...kotlin.matchAll(/catalogId = "([^"]+)"[\s\S]*?price = (\d+)L,[\s\S]*?category = ShopCategory\.(\w+),[\s\S]*?consumable = (true|false),/g)]
    .map(([, id, price, category, stackable]) => [id, Number(price), category.toLowerCase(), stackable === "true"]);
  const rules = [...fs.readFileSync("firestore.rules", "utf8").matchAll(/'([^']+)': \[(\d+), '([^']+)', (true|false)\]/g)]
    .map(([, id, price, category, stackable]) => [id, Number(price), category, stackable === "true"]);
  assert.ok(offers.length > 0);
  assert.deepEqual(rules.sort(), offers.sort());
});

function googleAccount(uid, minorAuthorization = true, tutorQa = false) {
  return testEnv.authenticatedContext(uid, {
    firebase: {sign_in_provider: "google.com"},
    kiani_minor_registration_authorized: minorAuthorization,
    kiani_adult_ai_qa: tutorQa
  }).firestore();
}

async function authorizeRegistration(uid, ageBand, expiresAt = new Date(Date.now() + 600_000)) {
  await testEnv.withSecurityRulesDisabled(ctx =>
    ctx.firestore().doc(`registrationAuthorizations/${uid}`).set({ageBand, expiresAt}));
}

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function validProfilePayload(uid, ts = pastDate()) {
  return {
    userId: uid,
    nickname: "Valentina",
    age: 16,
    gender: "femenino",
    grade: "decimo",
    onboardingCompleted: true,
    testCompleted: false,
    primaryApproach: "experiencial",
    secondaryApproaches: ["activo", "problemas"],
    approachScores: { experiencial: 78, activo: 65 },
    strengths: ["Aprende resolviendo casos reales"],
    strategies: ["Simulaciones y ejemplos cotidianos"],
    profileExplanation: "Aprendes mejor conectando conceptos con situaciones prácticas.",
    confidencePercent: 84,
    evolutionNotice: "",
    xp: 0,
    level: 1,
    eduCoins: 0,
    koinPolicy: 1,
    streakDays: 0,
    longestStreak: 0,
    streakProtectors: 0,
    xpMultiplierRemaining: 0,
    extraHints: 2,
    dailyGoalLessons: 2,
    dailyLessonsCompleted: 0,
    lastActiveDate: "2026-11-27",
    activeDates: ["2026-11-27"],
    passingGrade: 3.0,
    unlockedBadges: ["primer_paso"],
    completedMissionsDate: "2026-11-27",
    completedMissionIds: [],
    claimedStreakMilestones: [],
    createdAt: ts,
    updatedAt: ts,
  };
}

function validPetPayload(uid, ts = pastDate()) {
  return {
    userId: uid,
    name: "Chispita",
    hatched: true,
    stage: "bebe",
    food: 85,
    happiness: 90,
    energy: 80,
    hygiene: 90,
    fitness: 70,
    education: 75,
    rest: 85,
    affection: 95,
    intelligence: 15,
    strength: 10,
    creativity: 12,
    agility: 11,
    curiosity: 18,
    petXp: 25,
    equippedSkin: "skin_default",
    equippedOutfit: "",
    equippedDecor: "",
    houseExpanded: false,
    unlockedAnimations: ["saludo"],
    lastDialogue: "¡Hoy aprendimos algo nuevo juntos!",
    memories: ["Nacimiento tras descubrir perfil experiencial"],
    createdAt: ts,
    updatedAt: ts,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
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
    await authorizeRegistration(ALICE_UID, "minor");
  }
});

test("Unauthenticated users are denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("topics").get()
  );
});

test("Owner can create, read, and partially update StudentProfile; ghost fields & future timestamps rejected", async () => {
  const aliceDb = googleAccount(ALICE_UID);
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, created))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Valid gamification update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 120,
      level: 2,
      streakDays: 1,
      updatedAt: pastDate(1000),
    })
  );

  // Reject ghost field (Shadow Update Test)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 200,
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 150,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject listing /users root collection
  await assertFails(aliceDb.collection("users").get());
});

test("Cross-user isolation: Bob cannot read or mutate Alice's profile or subcollections", async () => {
  const aliceDb = googleAccount(ALICE_UID);
  const bobDb = googleAccount(BOB_UID);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("pets")
      .doc("companion")
      .set(validPetPayload(ALICE_UID))
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ nickname: "Hacker", updatedAt: pastDate() })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("pets").get()
  );
});

test("VirtualPet, LearningTopic, Inventory, Evaluation, Transaction, and TutorMessage lifecycle", async () => {
  const aliceDb = googleAccount(ALICE_UID);
  const ts = pastDate(8000);
  await assertSucceeds(aliceDb.doc(`users/${ALICE_UID}`).set(validProfilePayload(ALICE_UID, ts)));

  // Pet create & care update
  const petRef = aliceDb.collection("users").doc(ALICE_UID).collection("pets").doc("companion");
  await assertSucceeds(petRef.set(validPetPayload(ALICE_UID, ts)));
  await assertSucceeds(
    petRef.update({ food: 100, happiness: 95, updatedAt: pastDate(1000) })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("pets").get()
  );

  // Topic create, list, & mastery update
  const topicRef = aliceDb.collection("users").doc(ALICE_UID).collection("topics").doc("topic_tutela");
  await assertSucceeds(
    topicRef.set({
      userId: ALICE_UID,
      title: "Qué es una acción de tutela",
      subject: "Constitución y Democracia",
      summary: "Mecanismo constitucional colombiano para proteger derechos fundamentales.",
      masteryStatus: "en_aprendizaje",
      recommendedApproach: "experiencial",
      totalLessons: 4,
      completedLessons: 1,
      lessonTitles: ["¿Qué protege?", "Cuándo procede", "Caso práctico", "Reto final"],
      bestGrade: 4.5,
      averageGrade: 4.5,
      attemptsCount: 1,
      difficultyLevel: 2,
      reviewIntervalDays: 1,
      nextReviewEpochMs: Date.now() + 86400000,
      firstLessonBonusClaimed: true,
      topicCompletionBonusClaimed: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    topicRef.update({
      masteryStatus: "comprendido",
      completedLessons: 2,
      reviewIntervalDays: 3,
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("topics").get()
  );

  // Reject topic with @DocumentId "id" key inside payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("topics").doc("topic_bad").set({
      id: "topic_bad",
      userId: ALICE_UID,
      title: "Bad Topic",
      subject: "Matemáticas",
      masteryStatus: "no_estudiado",
      totalLessons: 3,
      completedLessons: 0,
      difficultyLevel: 1,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // EvaluationRecord create succeeds; update forbidden (immutable grades)
  const evalRef = aliceDb.collection("users").doc(ALICE_UID).collection("evaluations").doc("eval_1");
  await assertSucceeds(
    evalRef.set({
      userId: ALICE_UID,
      topicId: "topic_tutela",
      topicTitle: "Qué es una acción de tutela",
      evaluationType: "quiz_leccion",
      approachUsed: "experiencial",
      grade: 4.6,
      passed: true,
      correctCount: 4,
      totalCount: 5,
      aiFeedback: "Excelente aplicación del artículo 86 de la Constitución.",
      weakConcepts: ["Plazo de 10 días"],
      createdAt: ts,
    })
  );
  await assertFails(evalRef.update({ grade: 5.0 }));

  // Out-of-range Colombian grade (> 5.0) rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("evaluations").doc("eval_invalid").set({
      userId: ALICE_UID,
      topicId: "topic_tutela",
      topicTitle: "Qué es una acción de tutela",
      evaluationType: "quiz_leccion",
      grade: 5.5,
      passed: true,
      correctCount: 5,
      totalCount: 5,
      createdAt: ts,
    })
  );

  // CoinTransaction append-only (update & delete forbidden)
  const txRef = aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_lesson_1");
  await assertFails(
    txRef.set({
      userId: ALICE_UID,
      txType: "earn",
      amount: 15,
      reason: "Lección completada",
      referenceKey: "tx_lesson_1",
      balanceAfter: 15,
      createdAt: ts,
    })
  );
  await assertFails(txRef.update({ amount: 9999 }));
  await assertFails(txRef.delete());

  const invRef = aliceDb.collection("users").doc(ALICE_UID).collection("inventory").doc("fruta_lulo");
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(invRef.path).set({
      userId: ALICE_UID, catalogId: "fruta_lulo", name: "Lulo fresco", category: "comida",
      quantity: 2, equipped: false, createdAt: ts, updatedAt: ts, koinVerified: true,
    });
  });
  await assertSucceeds(invRef.update({ quantity: 1, updatedAt: pastDate(1000) }));
  await assertFails(invRef.update({ quantity: 2, updatedAt: pastDate(1000) }));

  // Tutor history is restricted to the separate adult QA scope.
  const path = "tutor_messages/msg_1";
  const message = (uid) => ({userId: uid, sender: "user", text: "¿Qué es una palabra esdrújula?", createdAt: ts});
  await assertFails(googleAccount(ALICE_UID, true, true).doc(`users/${ALICE_UID}/${path}`).set(message(ALICE_UID)));
  await authorizeRegistration(BOB_UID, "adult");
  const adult = googleAccount(BOB_UID, false);
  await assertSucceeds(adult.doc(`users/${BOB_UID}`).set({...validProfilePayload(BOB_UID, ts), age: 22}));
  await assertFails(adult.doc(`users/${BOB_UID}/${path}`).set(message(BOB_UID)));
  const msgRef = googleAccount(BOB_UID, false, true).doc(`users/${BOB_UID}/${path}`);
  await assertFails(msgRef.set({...message(BOB_UID), sender: "model"}));
  await assertSucceeds(msgRef.set(message(BOB_UID)));
  await assertFails(msgRef.update({ text: "Edited" }));
});

test("Extended Kiani pedagogy, adaptive mini-test, and mochi pet fields pass rules; invalid enums fail", async () => {
  const aliceDb = googleAccount(ALICE_UID);
  const ts = pastDate(5000);

  // Extended StudentProfile with strategyEvidenceScores, subjectStrategyMap, stagnationAlertTopicId
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validProfilePayload(ALICE_UID, ts),
      strategyEvidenceScores: {
        constructivismo: 80,
        kolb_experiencial: 86,
        metodo_socratico: 78,
      },
      subjectStrategyMap: {
        Derecho: "metodo_socratico",
        Matemáticas: "aprendizaje_problemas",
        Japonés: "repeticion_espaciada",
      },
      stagnationAlertTopicId: "topic_algebra_1",
    })
  );

  // Extended VirtualPet mochi fields
  const petRef = aliceDb.collection("users").doc(ALICE_UID).collection("pets").doc("companion");
  await assertSucceeds(
    petRef.set({
      ...validPetPayload(ALICE_UID, ts),
      name: "Yuls",
      emotionalState: "radiante",
      giftCount: 2,
      lastVisitEpochMs: Date.now() - 1000,
      equippedAccessory: "",
    })
  );
  // Action 1: Rename pet from Yuls to Kiani
  await assertSucceeds(
    petRef.update({
      name: "Kiani",
      lastDialogue: "¡Me encanta mi nuevo nombre, Kiani!",
      updatedAt: pastDate(600),
    })
  );
  // Action 2: Give gift & update emotional state
  await assertSucceeds(
    petRef.update({
      emotionalState: "orgulloso",
      giftCount: 3,
      updatedAt: pastDate(500),
    })
  );

  // Adaptive mini-test evaluation record with strategyUsed, subject, hintsUsed, miniTestReevaluation
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("evaluations").doc("eval_minitest").set({
      userId: ALICE_UID,
      topicId: "topic_algebra_1",
      topicTitle: "Ecuaciones cuadráticas",
      subject: "Álgebra",
      evaluationType: "minitest_adaptativo",
      approachUsed: "problemas",
      strategyUsed: "aprendizaje_problemas",
      grade: 4.2,
      passed: true,
      correctCount: 4,
      totalCount: 4,
      hintsUsed: 1,
      miniTestReevaluation: true,
      aiFeedback: "Excelente avance al cambiar de estrategia pedagógica.",
      weakConcepts: [],
      createdAt: ts,
    })
  );

  // Invalid inventory category rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("inventory").doc("bad_cat").set({
      userId: ALICE_UID,
      catalogId: "bad_cat",
      name: "Item ilegal",
      category: "arma_prohibida",
      quantity: 1,
      equipped: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("EduCoins & streak security: rejects spoofed initial balance, inflated jumps, streak spoofing, mismatched referenceKey, and duplicate rewards", async () => {
  const aliceDb = googleAccount(ALICE_UID);
  const ts = pastDate(6000);
  const userRef = aliceDb.collection("users").doc(ALICE_UID);

  // 1. Reject creating a profile with non-zero initial EduCoins or XP
  await assertFails(
    userRef.set({
      ...validProfilePayload(ALICE_UID, ts),
      eduCoins: 500,
    })
  );
  await assertFails(
    userRef.set({
      ...validProfilePayload(ALICE_UID, ts),
      streakDays: 30,
    })
  );

  // 2. Valid zero-start profile creation succeeds
  await assertSucceeds(userRef.set(validProfilePayload(ALICE_UID, ts)));

  await assertSucceeds(userRef.update({ xp: 120, level: 1, streakDays: 1, updatedAt: pastDate() }));
  await assertFails(userRef.update({ eduCoins: 150, updatedAt: pastDate() }));

  // 5. Reject inflated EduCoins jump (+890 > 400 normal cap)
  await assertFails(
    userRef.update({
      eduCoins: 1000,
      updatedAt: pastDate(2000),
    })
  );

  // 6. Reject inflated XP jump (+580 > 500 cap) and decreasing XP
  await assertFails(
    userRef.update({
      xp: 700,
      updatedAt: pastDate(2000),
    })
  );
  await assertFails(
    userRef.update({
      xp: 50,
      updatedAt: pastDate(2000),
    })
  );

  // 7. Reject streak spoofing (jumping from 1 to 30 in a single update)
  await assertFails(
    userRef.update({
      streakDays: 30,
      claimedStreakMilestones: [30],
      eduCoins: 710,
      updatedAt: pastDate(1800),
    })
  );

  // 8. Reject transaction with amount > 2500
  const inflatedTxRef = userRef.collection("transactions").doc("tx_inflated_1");
  await assertFails(
    inflatedTxRef.set({
      userId: ALICE_UID,
      txType: "earn",
      amount: 3000,
      reason: "Recompensa inflada",
      referenceKey: "tx_inflated_1",
      balanceAfter: 3110,
      createdAt: pastDate(1500),
    })
  );

  // 9. Reject transaction with mismatched referenceKey != txId
  const mismatchTxRef = userRef.collection("transactions").doc("tx_lesson_real");
  await assertFails(
    mismatchTxRef.set({
      userId: ALICE_UID,
      txType: "earn",
      amount: 25,
      reason: "Quiz aprobado",
      referenceKey: "different_key",
      balanceAfter: 135,
      createdAt: pastDate(1500),
    })
  );

  // 11. Legitimate 29 -> 30 day streak milestone (+640 coins) succeeds, and replaying 30-day bonus fails
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).update({
      streakDays: 29,
      claimedStreakMilestones: [7],
    });
  });
  await assertSucceeds(
    userRef.update({
      streakDays: 30,
      claimedStreakMilestones: [7, 30],
      updatedAt: pastDate(800),
    })
  );
  // Attempting another +640 jump now that 30 is already claimed must fail
  await assertFails(
    userRef.update({
      streakDays: 31,
      claimedStreakMilestones: [7, 30],
      eduCoins: 1390,
      updatedAt: pastDate(600),
    })
  );
});




test("Registration supports adult and independent learners without relaxing ownership", async () => {
  await authorizeRegistration(ALICE_UID, "adult");
  const aliceDb = googleAccount(ALICE_UID);
  const bobDb = googleAccount(BOB_UID);
  const ref = aliceDb.collection("users").doc(ALICE_UID);
  await assertSucceeds(ref.set({
    ...validProfilePayload(ALICE_UID), age: 42, grade: "universitario"
  }));
  for (const grade of ["primaria", "secundaria", "decimo", "undecimo", "tecnico", "universitario", "posgrado", "autodidacta", "otro"]) {
    await assertSucceeds(ref.update({ grade, updatedAt: pastDate() }));
  }
  await assertSucceeds(ref.update({ age: 120, updatedAt: pastDate() }));
  await assertFails(ref.update({ age: 121, updatedAt: pastDate() }));
  await assertFails(ref.update({ age: 9, updatedAt: pastDate() }));
  await assertFails(ref.update({ grade: "inventado", updatedAt: pastDate() }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({
    grade: "autodidacta", updatedAt: pastDate()
  }));
});

test("Mochi shop transaction commits balance, catalog ownership and ledger together", async () => {
  const assert = require("node:assert/strict");
  const owner = googleAccount(ALICE_UID);
  const user = owner.collection("users").doc(ALICE_UID);
  const item = user.collection("inventory").doc("ropa_basica");
  const ledger = user.collection("transactions").doc("koin_buy_ropa_basica");

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID)
      .set({ ...validProfilePayload(ALICE_UID), eduCoins: 119 });
  });

  const buy = (price = 120) => owner.runTransaction(async (tx) => {
    const [profile, ownership, entry] = await Promise.all([tx.get(user), tx.get(item), tx.get(ledger)]);
    const balance = profile.data().eduCoins;
    if (balance < 120 || ownership.exists || entry.exists) throw new Error("Purchase rejected");
    tx.update(user, { eduCoins: balance - price, lastKoinReceipt: ledger.id, updatedAt: serverTimestamp() });
    tx.set(item, {
      userId: ALICE_UID, catalogId: "ropa_basica", name: "Chaqueta universitaria Kiani",
      category: "ropa", quantity: 1, equipped: false, createdAt: serverTimestamp(), updatedAt: serverTimestamp(), koinVerified: true,
    });
    tx.set(ledger, {
      userId: ALICE_UID, txType: "spend", catalogId: item.id, amount: price, koinVerified: true, reason: "Compra: Chaqueta universitaria Kiani",
      referenceKey: ledger.id, balanceAfter: balance - price, createdAt: serverTimestamp(),
    });
  });

  await assert.rejects(buy(), /Purchase rejected/);
  assert.equal((await item.get()).exists, false);
  assert.equal((await ledger.get()).exists, false);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).update({ eduCoins: 250 });
  });
  await assertFails(buy(1));
  const outcomes = await Promise.allSettled([buy(), buy()]);
  assert.equal(outcomes.filter((outcome) => outcome.status === "fulfilled").length, 1,
    outcomes.map((outcome) => outcome.reason?.message).join("\n"));
  assert.equal((await user.get({ source: "server" })).data().eduCoins, 130);
  assert.equal((await item.get({ source: "server" })).data().quantity, 1);
  assert.equal((await ledger.get({ source: "server" })).data().amount, 120);
});

test("one debit grants exactly one catalog unit and its defined benefit", async () => {
  const db = googleAccount(ALICE_UID);
  const user = db.collection("users").doc(ALICE_UID);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(user.path).set({...validProfilePayload(ALICE_UID), eduCoins: 100});
  });

  const item = user.collection("inventory").doc("ventaja_pistas");
  const other = user.collection("inventory").doc("fruta_lulo");
  const stack = (doc, category) => ({
    userId: ALICE_UID, catalogId: doc.id, name: doc.id, category, quantity: 1, equipped: false,
    createdAt: serverTimestamp(), updatedAt: serverTimestamp(), koinVerified: true,
  });
  const receipt = (key) => user.collection("transactions").doc("koin_buy_ventaja_pistas_" + key.repeat(32));
  const buy = (doc, balanceAfter, hints, extraStock = false, restock = false) => {
    const batch = db.batch();
    batch.update(user, {eduCoins: balanceAfter, lastKoinReceipt: doc.id, extraHints: hints, updatedAt: serverTimestamp()});
    batch.set(doc, {userId: ALICE_UID, txType: "spend", amount: 15, reason: "Pistas", catalogId: item.id,
      referenceKey: doc.id, balanceAfter, createdAt: serverTimestamp(), koinVerified: true});
    if (restock) batch.update(item, {quantity: 2, updatedAt: serverTimestamp()});
    else batch.set(item, stack(item, "ventaja"));
    if (extraStock) batch.set(other, stack(other, "comida"));
    return batch.commit();
  };
  await assertFails(buy(receipt("a"), 85, 500));
  await assertFails(buy(receipt("a"), 85, 5, true));
  assert.equal((await other.get()).exists, false);
  await assertSucceeds(buy(receipt("a"), 85, 5));
  await assertFails(buy(receipt("a"), 70, 8, false, true));
  await assertSucceeds(buy(receipt("b"), 70, 8, false, true));
  assert.equal((await user.get()).data().extraHints, 8);
  assert.equal((await user.get()).data().eduCoins, 70);
  assert.equal((await item.get()).data().quantity, 2);
});

test("Mochi care and wardrobe transactions survive contention, slot changes and rejected writes", async () => {
  const assert = require("node:assert/strict");
  const db = googleAccount(ALICE_UID);
  const user = db.collection("users").doc(ALICE_UID);
  const companion = user.collection("pets").doc("companion");
  const inventory = user.collection("inventory");
  const food = inventory.doc("fruta_lulo");
  const toy = inventory.doc("juguete_basico");
  const glasses = inventory.doc("accesorio_gafas_estudio");
  const sprout = inventory.doc("accesorio_brote_mochi");
  const details = (id, category, equipped = false) => ({
    userId: ALICE_UID, category, catalogId: id, name: id, quantity: 1, equipped,
    createdAt: pastDate(), updatedAt: pastDate(), koinVerified: true,
  });

  const equip = (next) => db.runTransaction(async (tx) => {
    const [pet, owned] = await Promise.all([tx.get(companion), tx.get(next)]);
    if (!owned.exists || owned.data().quantity < 1) throw new Error("Ownership required");
    const previous = pet.data().equippedAccessory;
    const old = previous ? await tx.get(inventory.doc(previous)) : null;
    tx.update(companion, { equippedAccessory: next.id, updatedAt: pastDate() });
    tx.update(next, { equipped: true, updatedAt: pastDate() });
    if (old?.exists) tx.update(old.ref, { equipped: false, updatedAt: pastDate() });
  });

  await assertSucceeds(user.set(validProfilePayload(ALICE_UID)));
  await companion.set({ ...validPetPayload(ALICE_UID), food: 55 });
  await assert.rejects(equip(sprout), /Ownership required/);
  await assertFails(companion.update({ equippedAccessory: sprout.id, updatedAt: pastDate() }));
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const stock = ctx.firestore().collection("users").doc(ALICE_UID).collection("inventory");
    for (const [doc, category] of [[glasses, "accesorio"], [sprout, "accesorio"], [food, "comida"], [toy, "juguete"]]) {
      await stock.doc(doc.id).set(details(doc.id, category));
    }
  });
  await equip(glasses);
  await equip(sprout);
  assert.equal((await companion.get({ source: "server" })).data().equippedAccessory, sprout.id);
  assert.equal((await glasses.get({ source: "server" })).data().equipped, false);
  assert.equal((await sprout.get({ source: "server" })).data().equipped, true);

  const feed = () => db.runTransaction(async (tx) => {
    const [pet, portion] = await Promise.all([tx.get(companion), tx.get(food)]);
    if (portion.data().quantity < 1) throw new Error("Out of food");
    tx.update(food, { quantity: portion.data().quantity - 1, updatedAt: pastDate() });
    tx.update(companion, { food: pet.data().food + 18, updatedAt: pastDate() });
  });
  const outcomes = await Promise.allSettled([feed(), feed()]);
  assert.equal(outcomes.filter((outcome) => outcome.status === "fulfilled").length, 1);
  assert.equal((await food.get({ source: "server" })).data().quantity, 0);
  assert.equal((await companion.get({ source: "server" })).data().food, 73);

  await db.runTransaction(async (tx) => {
    const [pet, owned] = await Promise.all([tx.get(companion), tx.get(toy)]);
    if (!owned.exists || owned.data().quantity < 1) throw new Error("Ownership required");
    tx.update(companion, { creativity: pet.data().creativity + 8, updatedAt: pastDate() });
  });
  assert.equal((await toy.get({ source: "server" })).data().quantity, 1);
  assert.equal((await companion.get({ source: "server" })).data().creativity, 20);

  const failed = db.batch();
  failed.update(companion, { food: 88, updatedAt: pastDate() });
  failed.update(food, { quantity: -1, updatedAt: pastDate() });
  await assertFails(failed.commit());
  assert.equal((await companion.get({ source: "server" })).data().food, 73);
  assert.equal((await food.get({ source: "server" })).data().quantity, 0);
});

test("clients cannot mint Koins or grant themselves stock", async () => {
  const owner = googleAccount(ALICE_UID);
  const user = owner.collection("users").doc(ALICE_UID);
  await user.set(validProfilePayload(ALICE_UID));
  await assertFails(user.update({ eduCoins: 15, updatedAt: pastDate() }));
  await assertFails(user.collection("inventory").doc("ropa_basica").set({
    userId: ALICE_UID, catalogId: "ropa_basica", name: "Chaqueta universitaria Kiani",
    category: "ropa", quantity: 1, equipped: false, createdAt: pastDate(), updatedAt: pastDate(),
  }));
});

test("reviewed study credits the canonical amount once under concurrent retries", async () => {
  const assert = require("node:assert/strict");
  const owner = googleAccount(ALICE_UID);
  const user = owner.collection("users").doc(ALICE_UID);
  await user.set(validProfilePayload(ALICE_UID));
  const kind = "COMPLETE_LESSON";
  const sourceKey = "verified_lesson_2";
  const id = rewardKey(kind, sourceKey);
  const evidence = user.collection("reviewedStudy").doc(id);
  const review = {userId: ALICE_UID, kind, sourceKey, approved: true, reviewRef: "staff-review-2"};
  await assertFails(evidence.set(review));
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await assert.rejects(creditReviewedStudy(db, serverTimestamp, ALICE_UID, id), /revisión/);
    await db.doc(evidence.path).set(review);
    const grants = await Promise.all(Array.from({length: 5},
      () => creditReviewedStudy(db, serverTimestamp, ALICE_UID, id)));
    assert.equal(grants.filter((grant) => !grant.replayed).length, 1);
    assert.ok(grants.every((grant) => grant.amount === 15 && grant.balanceAfter === 15));
  });
  assert.equal((await user.get()).data().eduCoins, 15);
  const history = await user.collection("transactions").get();
  assert.equal(history.size, 1);
  await assertFails(history.docs[0].ref.update({amount: 50}));
  await assertFails(user.update({eduCoins: 30, updatedAt: pastDate()}));
});

test("legacy balances and stock require one verified reconciliation", async () => {
  const assert = require("node:assert/strict");
  const owner = googleAccount(ALICE_UID);
  const user = owner.collection("users").doc(ALICE_UID);
  const item = user.collection("inventory").doc("fruta_lulo");
  const approval = user.collection("koinReconciliation").doc("approval");
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const legacy = validProfilePayload(ALICE_UID);
    delete legacy.koinPolicy;
    await db.doc(user.path).set({...legacy, eduCoins: 200});
    await db.doc(item.path).set({userId: ALICE_UID, catalogId: item.id, name: "Lulo",
      category: "comida", quantity: 4, equipped: false, createdAt: pastDate(), updatedAt: pastDate()});
    await assert.rejects(reconcileReviewedWallet(db, serverTimestamp, ALICE_UID), /conciliación/);
  });
  await assertFails(user.update({koinPolicy: 1, updatedAt: serverTimestamp()}));
  await assertFails(user.delete());
  await assertFails(item.update({quantity: 3, updatedAt: serverTimestamp()}));
  const reviewed = {userId: ALICE_UID, approved: true, reviewRef: "wallet-review-1",
    observedBalance: 200, balance: 115, stock: [{itemId: item.id, quantity: 2}]};
  await assertFails(approval.set(reviewed));
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.doc(approval.path).set(reviewed);
    assert.equal(await reconcileReviewedWallet(db, serverTimestamp, ALICE_UID), true);
    assert.equal(await reconcileReviewedWallet(db, serverTimestamp, ALICE_UID), false);
  });
  assert.equal((await user.get()).data().eduCoins, 115);
  assert.equal((await item.get()).data().quantity, 2);
  assert.equal((await item.get()).data().koinVerified, true);
});


test("Fresh university profile uses the Android registration fields and protected wallet", async () => {
  await authorizeRegistration(ALICE_UID, "adult");
  const db = googleAccount(ALICE_UID);
  const profile = db.collection("users").doc(ALICE_UID);
  const data = {
    ...validProfilePayload(ALICE_UID),
    age: 22,
    grade: "universitario",
    gender: "prefiero_no_responder",
    secondaryApproaches: ["activo"],
    approachScores: Object.fromEntries(["experiencial", "significativo", "descubrimiento", "problemas", "observacional", "reflexivo", "activo", "multisensorial"].map(key => [key, 50])),
    strengths: [], strategies: [], profileExplanation: "", confidencePercent: 0,
    lastActiveDate: "", activeDates: [], unlockedBadges: [],
    strategyEvidenceScores: {}, subjectStrategyMap: {}, stagnationAlertTopicId: "",
    createdAt: serverTimestamp(), updatedAt: serverTimestamp()
  };
  await assertSucceeds(profile.set(data));
  const saved = (await profile.get()).data();
  if (saved.grade !== "universitario" || saved.age !== 22 || saved.koinPolicy !== 1 || saved.eduCoins !== 0) {
    throw new Error("Incorrect registration persistence");
  }
  await assertFails(profile.update({eduCoins: 5000, updatedAt: serverTimestamp()}));
});

test("Incomplete profile can finish onboarding as a 22-year-old university student", async () => {
  const db = googleAccount(ALICE_UID);
  const profile = db.collection("users").doc(ALICE_UID);
  await assertSucceeds(profile.set({
    ...validProfilePayload(ALICE_UID),
    onboardingCompleted: false,
    age: 16,
    grade: "decimo",
    createdAt: serverTimestamp(), updatedAt: serverTimestamp(),
  }));
  await authorizeRegistration(ALICE_UID, "adult");
  await assertSucceeds(profile.update({
    nickname: "Vale",
    age: 22,
    gender: "prefiero_no_responder",
    grade: "universitario",
    onboardingCompleted: true,
    updatedAt: serverTimestamp(),
  }));
  const saved = (await profile.get()).data();
  if (saved.grade !== "universitario" || saved.age !== 22 ||
      saved.onboardingCompleted !== true || saved.koinPolicy !== 1) {
    throw new Error("Incorrect onboarding update persistence");
  }
});


test("Only Google sessions can create or recover a profile for the same UID", async () => {
  const owner = googleAccount(ALICE_UID).collection("users").doc(ALICE_UID);
  const password = testEnv.authenticatedContext(ALICE_UID, {firebase: {sign_in_provider: "password"}})
    .firestore().collection("users").doc(ALICE_UID);
  const unverified = testEnv.authenticatedContext(ALICE_UID).firestore().collection("users").doc(ALICE_UID);
  await assertFails(password.set(validProfilePayload(ALICE_UID)));
  await assertFails(unverified.set(validProfilePayload(ALICE_UID)));
  await assertSucceeds(owner.set(validProfilePayload(ALICE_UID)));
  await assertFails(password.get());
  await assertFails(unverified.get());
  const reopened = googleAccount(ALICE_UID).collection("users").doc(ALICE_UID);
  assert.equal((await assertSucceeds(reopened.get())).data().nickname, "Valentina");
  await assertFails(googleAccount(BOB_UID).collection("users").doc(ALICE_UID).get());
});

test("Google can read its missing profile before approval, but cannot create it", async () => {
  const ownProfile = googleAccount(BOB_UID).collection("users").doc(BOB_UID);
  assert.equal((await assertSucceeds(ownProfile.get({source: "server"}))).exists, false);
  await assertFails(ownProfile.set({
    ...validProfilePayload(BOB_UID),
    age: 22,
    grade: "universitario",
    createdAt: serverTimestamp(),
    updatedAt: serverTimestamp(),
  }));
  await assertFails(googleAccount(ALICE_UID).collection("users").doc(BOB_UID).get({source: "server"}));
});

test("Default-deny alone returns permission-denied even for an empty Google-owned profile", async () => {
  const denyEnvironment = await initializeTestEnvironment({
    projectId: `${PROJECT_ID}-deny`,
    firestore: {
      host: emulatorHost,
      port: emulatorPort,
      rules: "rules_version = '2'; service cloud.firestore { match /databases/{db}/documents { match /{doc=**} { allow read, write: if false; } } }",
    },
  });
  try {
    const db = denyEnvironment.authenticatedContext(BOB_UID, {firebase: {sign_in_provider: "google.com"}}).firestore();
    await assert.rejects(db.collection("users").doc(BOB_UID).get({source: "server"}), {
      code: "permission-denied",
    });
  } finally {
    await denyEnvironment.cleanup();
  }
});

test("All nine academic levels and the registration age limits round-trip", async () => {
  const levels = ["primaria", "secundaria", "decimo", "undecimo", "tecnico",
    "universitario", "posgrado", "autodidacta", "otro"];
  for (const [index, grade] of levels.entries()) {
    const uid = "student_" + index;
    const age = index === 0 ? 10 : index === levels.length - 1 ? 120 : 22;
    await authorizeRegistration(uid, age < 18 ? "minor" : "adult");
    const doc = googleAccount(uid).collection("users").doc(uid);
    await assertSucceeds(doc.set({...validProfilePayload(uid), age, grade, gender: "prefiero_no_responder"}));
    const stored = (await assertSucceeds(googleAccount(uid).collection("users").doc(uid).get())).data();
    assert.deepEqual([stored.userId, stored.age, stored.grade, stored.gender], [uid, age, grade, "prefiero_no_responder"]);
  }
  const ref = googleAccount(ALICE_UID).collection("users").doc(ALICE_UID);
  for (const invalid of [{age: 9}, {age: 121}, {grade: "sin_validar"}, {gender: "datos_privados"},
    {nickname: "prueba@example.com"}, {nickname: "3001234567"}, {nickname: " "}, {birthDate: "obligatoria_no"}]) {
    await assertFails(ref.set({...validProfilePayload(ALICE_UID), ...invalid}));
  }
});

test("Completed registration cannot be reopened or used to self-authorize as an adult or add personal data", async () => {
  const ref = googleAccount(ALICE_UID).collection("users").doc(ALICE_UID);
  await assertSucceeds(ref.set({...validProfilePayload(ALICE_UID), age: 17, nickname: "Luz Ágil"}));
  for (const changes of [{age: 18}, {onboardingCompleted: false}, {nickname: "cuenta@example.com"},
    {nickname: "300-123-4567"}, {email: "cuenta@example.com"}]) {
    await assertFails(ref.update({...changes, updatedAt: serverTimestamp()}));
  }
  await assertSucceeds(ref.update({nickname: "Luz-10", grade: "undecimo", updatedAt: serverTimestamp()}));
  const stored = (await assertSucceeds(ref.get())).data();
  assert.deepEqual([stored.age, stored.onboardingCompleted, stored.nickname], [17, true, "Luz-10"]);
});

test("New or incomplete minor registration requires trusted authorization, not profile fields", async () => {
  const unauthorized = googleAccount(ALICE_UID, false).collection("users").doc(ALICE_UID);
  const authorized = googleAccount(ALICE_UID).collection("users").doc(ALICE_UID);
  await assertFails(unauthorized.set({...validProfilePayload(ALICE_UID), age: 10}));
  await assertFails(unauthorized.set({...validProfilePayload(ALICE_UID), age: 10,
    kiani_minor_registration_authorized: true}));
  await assertSucceeds(authorized.set({...validProfilePayload(ALICE_UID), age: 10, onboardingCompleted: false}));
  await assertFails(authorized.update({testCompleted: true, updatedAt: serverTimestamp()}));
  await assertFails(unauthorized.update({onboardingCompleted: true, updatedAt: serverTimestamp()}));
  await assertSucceeds(authorized.update({onboardingCompleted: true, updatedAt: serverTimestamp()}));
  assert.equal((await assertSucceeds(authorized.get())).data().age, 10);
  await authorizeRegistration(BOB_UID, "adult");
  const adult = googleAccount(BOB_UID, false).collection("users").doc(BOB_UID);
  await assertSucceeds(adult.set({...validProfilePayload(BOB_UID), age: 22, grade: "universitario"}));
});

test("Declared adult age cannot replace independently verified registration authorization", async () => {
  const uid = "new_unverified";
  const profile = googleAccount(uid, false).doc(`users/${uid}`);
  await assertFails(profile.set({...validProfilePayload(uid), age: 18, onboardingCompleted: true}));
  await assertFails(profile.set({...validProfilePayload(uid), age: 18, onboardingCompleted: false}));
  await authorizeRegistration(uid, "minor");
  await assertFails(profile.set({...validProfilePayload(uid), age: 18}));
  await authorizeRegistration(uid, "adult");
  await assertSucceeds(profile.set({...validProfilePayload(uid), age: 18}));
});

test("The retired review queue rejects Google client reads and writes", async () => {
  const uid = "old_registration_request";
  const request = googleAccount(uid).doc(`registrationRequests/${uid}`);
  await testEnv.withSecurityRulesDisabled(ctx => ctx.firestore().doc(request.path).set({createdAt: pastDate()}));
  await assertFails(request.get({source: "server"}));
  await assertFails(request.set({createdAt: serverTimestamp()}));
  await assertFails(request.delete());
});

test("Clients cannot read or grant their own trusted eligibility", async () => {
  const uid = "client_self_authorization";
  const db = googleAccount(uid);
  const authorization = db.doc(`registrationAuthorizations/${uid}`);
  await assertFails(authorization.set({ageBand: "adult", expiresAt: new Date(Date.now() + 600_000)}));
  await authorizeRegistration(uid, "adult");
  await assertFails(authorization.get({source: "server"}));
  await assertFails(authorization.delete());
  await assertSucceeds(db.doc(`users/${uid}`).set({...validProfilePayload(uid), age: 22, grade: "universitario"}));
});

test("An unfinished minor profile cannot declare adulthood after switching accounts", async () => {
  const uid = "minor_pending";
  await authorizeRegistration(uid, "minor");
  const authorized = googleAccount(uid).doc(`users/${uid}`);
  await assertSucceeds(authorized.set({...validProfilePayload(uid), age: 17, onboardingCompleted: false}));
  const other = googleAccount(BOB_UID).doc(authorized.path);
  await assertFails(other.update({age: 18, onboardingCompleted: true, updatedAt: serverTimestamp()}));
  const reopened = googleAccount(uid, false).doc(authorized.path);
  await assertFails(reopened.update({age: 18, onboardingCompleted: true, updatedAt: serverTimestamp()}));
  const saved = (await authorized.get()).data();
  assert.deepEqual([saved.age, saved.onboardingCompleted], [17, false]);
});

test("Revocation and expiry override stale Google minor authorization and preserve UID isolation", async () => {
  const uid = "minor_approved";
  const otherUid = "minor_other";
  await authorizeRegistration(uid, "minor");
  const authorized = googleAccount(uid);
  const profile = authorized.doc(`users/${uid}`);
  const approval = authorized.doc(`registrationAuthorizations/${uid}`);
  const other = googleAccount(otherUid);
  await assertFails(approval.get());
  await assertFails(approval.set({ageBand: "adult", expiresAt: new Date(Date.now() + 600_000)}));
  await assertFails(other.doc(profile.path).set(validProfilePayload(uid)));
  await assertFails(other.doc(`users/${otherUid}`).set(validProfilePayload(otherUid)));
  await assertSucceeds(profile.set({...validProfilePayload(uid), onboardingCompleted: false}));
  await authorizeRegistration(uid, "minor", pastDate());
  await assertFails(profile.update({onboardingCompleted: true, updatedAt: serverTimestamp()}));
  await authorizeRegistration(uid, "minor");
  await testEnv.withSecurityRulesDisabled(ctx => ctx.firestore().doc(approval.path).delete());
  await assertFails(profile.update({onboardingCompleted: true, updatedAt: serverTimestamp()}));
  await authorizeRegistration(uid, "minor");
  await assertSucceeds(profile.update({onboardingCompleted: true, updatedAt: serverTimestamp()}));
});

test("Declared consent is private, timestamped, immutable and revocable without granting eligibility", async () => {
  const uid = BOB_UID;
  const db = googleAccount(uid, false);
  const doc = db.doc("electronicConsents/" + uid);
  const evidence = {role: "guardian_declared", version: "consent-v1", acceptedAt: serverTimestamp(), revoked: false};
  await assertFails(googleAccount(ALICE_UID).doc("electronicConsents/" + uid).set(evidence));
  await assertFails(doc.set({...evidence, acceptedAt: pastDate()}));
  await assertFails(doc.set({...evidence, verified: true}));
  await assertSucceeds(doc.set(evidence));
  await assertSucceeds(doc.get());
  await assertFails(googleAccount(ALICE_UID).doc("electronicConsents/" + uid).get());
  await assertFails(db.doc("users/" + uid).set(validProfilePayload(uid)));
  await assertFails(doc.update({role: "adult_self"}));
  await assertSucceeds(doc.update({revoked: true, revokedAt: serverTimestamp()}));
  await assertFails(doc.update({revoked: false}));
  await assertFails(doc.delete());
});

test("Revoked electronic consent blocks existing profile and pet updates", async () => {
  const db = googleAccount(ALICE_UID);
  const profile = db.doc("users/" + ALICE_UID);
  await assertSucceeds(profile.set(validProfilePayload(ALICE_UID)));
  const consent = db.doc("electronicConsents/" + ALICE_UID);
  await assertSucceeds(consent.set({role:"guardian_declared", version:"consent-v1", acceptedAt:serverTimestamp(), revoked:false}));
  await assertSucceeds(consent.update({revoked:true, revokedAt:serverTimestamp()}));
  await assertFails(profile.update({nickname:"Valeria", updatedAt:serverTimestamp()}));
  await assertFails(profile.collection("pets").doc("mochi").set(validPetPayload(ALICE_UID)));
});

test("Automatic minimal enrollment requires active consent but no administrative approval", async () => {
  const db = googleAccount(BOB_UID, false);
  const enrollment = db.doc("basicEnrollments/" + BOB_UID);
  const receipt = db.doc("electronicConsents/" + BOB_UID);
  const payload = {grade:"secundaria", createdAt:serverTimestamp()};
  await assertFails(enrollment.set(payload));
  await assertSucceeds(receipt.set({role:"guardian_declared",version:"consent-v1",acceptedAt:serverTimestamp(),revoked:false}));
  await assertFails(enrollment.set({...payload, age:13}));
  await assertSucceeds(enrollment.set(payload));
  await assertSucceeds(enrollment.get());
  await assertFails(googleAccount(ALICE_UID).doc("basicEnrollments/" + BOB_UID).get());
  await assertFails(db.doc("users/" + BOB_UID).set(validProfilePayload(BOB_UID)));
  await assertSucceeds(receipt.update({revoked:true,revokedAt:serverTimestamp()}));
  await assertSucceeds(enrollment.delete());
  await assertFails(enrollment.set(payload));
});

test("Revocation before first profile prevents registration even with trusted authorization", async () => {
  const db = googleAccount(ALICE_UID);
  const consent = db.doc("electronicConsents/" + ALICE_UID);
  await assertSucceeds(consent.set({role:"guardian_declared",version:"consent-v1",acceptedAt:serverTimestamp(),revoked:false}));
  await assertSucceeds(consent.update({revoked:true,revokedAt:serverTimestamp()}));
  await assertFails(db.doc("users/" + ALICE_UID).set(validProfilePayload(ALICE_UID)));
});


test("Minimal enrollment cannot grant diagnostic, progress, pet or AI write privileges", async () => {
  const uid = BOB_UID;
  const db = googleAccount(uid, false);
  await assertSucceeds(db.doc("electronicConsents/" + uid).set({role:"guardian_declared",version:"consent-v1",acceptedAt:serverTimestamp(),revoked:false}));
  await assertSucceeds(db.doc("basicEnrollments/" + uid).set({grade:"secundaria",createdAt:serverTimestamp()}));
  const profile = db.doc("users/" + uid);
  await assertFails(profile.set(validProfilePayload(uid)));
  await assertFails(profile.collection("pets").doc("mochi").set(validPetPayload(uid)));
  await assertFails(db.doc("basicEnrollments/" + uid).update({externalAi:true}));
  await assertFails(db.doc("basicEnrollments/" + uid).update({testCompleted:true}));
});

```

## app/src/main/java/com/example/MainActivity.kt
Blob 8d68fb63c1998169ff218f6d294afeb0ecc45a34
```
package com.example

import android.os.Bundle
import com.example.data.model.EducationLevels
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import kotlinx.coroutines.CancellationException
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.EvaluationType
import com.example.data.model.InventoryItem
import com.example.data.model.LearningTopic
import com.example.data.model.ShopItem
import com.example.data.model.StudentProfile
import com.example.data.model.VirtualPet
import com.example.data.preferences.AccessibilityPreferences
import com.example.data.preferences.AccessibilitySettings
import com.example.data.preferences.FontStyleOption
import com.example.data.preferences.SessionRecoveryStore
import com.example.data.preferences.ThemeMode
import com.example.data.repository.GeminiAiRepository
import com.example.data.ai.KianiHttpsLearningGateway
import com.example.data.repository.MentiFirestoreRepository
import com.example.firebase.authStateFlow
import com.example.firebase.hasVerifiedGoogleSession
import com.example.firebase.hasActiveElectronicConsent
import com.example.firebase.consentExchangeInProgress
import com.example.firebase.configureAppCheck
import com.example.firebase.signOutUser
import com.example.integration.Mochi3dConnection
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LearnScreen
import com.example.ui.screens.LearningTestScreen
import com.example.ui.screens.LessonPlayerScreen
import com.example.ui.screens.MinigameScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PetWorldScreen
import com.example.ui.screens.ProfileRevealAndHatchScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ProgressScreen
import com.example.ui.theme.MentiTheme
import com.example.ui.viewmodel.DashboardData
import com.example.ui.viewmodel.LessonSessionUiState
import com.example.ui.viewmodel.MentiViewModel
import com.example.ui.viewmodel.MochiCareFeedback
import com.example.ui.viewmodel.MinigameUiState
import com.example.ui.viewmodel.SyncState
import com.example.ui.viewmodel.ProfileSyncFailure
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import androidx.compose.material3.Button
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Source
import kotlinx.coroutines.withTimeoutOrNull

internal const val ROUTE_HOME = "home"
internal const val ROUTE_LEARN = "learn"
internal const val ROUTE_PROGRESS = "progress"
internal const val ROUTE_PROFILE = "profile"
internal const val ROUTE_PET = "pet"

private enum class MainTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME(ROUTE_HOME, R.string.nav_home, Icons.Rounded.Home, Icons.Outlined.Home),
    LEARN(ROUTE_LEARN, R.string.nav_learn, Icons.Rounded.MenuBook, Icons.Outlined.MenuBook),
    PET(ROUTE_PET, R.string.nav_pet, Icons.Rounded.Pets, Icons.Outlined.Pets),
    PROFILE(ROUTE_PROFILE, R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.Person)
}

internal class AccountViewModels : ViewModel() {
    private var uid: String? = null
    private val owner = object : ViewModelStoreOwner {
        override val viewModelStore = ViewModelStore()
    }

    fun forAccount(nextUid: String?): ViewModelStoreOwner {
        if (uid != nextUid) {
            owner.viewModelStore.clear()
            uid = nextUid
        }
        return owner
    }

    override fun onCleared() = owner.viewModelStore.clear()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1 (MANDATORY): Configure App Check with launch intent before any UI or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val a11yPrefs = AccessibilityPreferences(applicationContext)

        setContent {
            val accessibility by a11yPrefs.settingsFlow.collectAsStateWithLifecycle(
                initialValue = AccessibilitySettings()
            )
            // A CI APK may compile without google-services.json. Never crash or simulate login.
            val firebaseConfigured = remember {
                FirebaseApp.getApps(applicationContext).any { it.name == FirebaseApp.DEFAULT_APP_NAME }
            }
            if (!firebaseConfigured) {
                MentiTheme(accessibility = accessibility) {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            Text("Kiani necesita la configuración de Firebase para conectar tu cuenta. Esta versión todavía no permite iniciar sesión.", textAlign = TextAlign.Center)
                        }
                    }
                }
                return@setContent
            }
            val currentUser by Firebase.auth.authStateFlow().collectAsStateWithLifecycle(
                initialValue = Firebase.auth.currentUser
            )

            val accountModels: AccountViewModels = viewModel(factory = viewModelFactory {
                initializer { AccountViewModels() }
            })
            val consentPending by consentExchangeInProgress.collectAsStateWithLifecycle()
            val user = currentUser
            val accountOwner = accountModels.forAccount(user?.uid)
            var verificationAttempt by remember(user?.uid) { mutableStateOf(0) }
            var verified by remember(user?.uid, verificationAttempt) { mutableStateOf(false) }
            var verificationError by remember(user?.uid, verificationAttempt) { mutableStateOf<ProfileSyncFailure?>(null) }
            LaunchedEffect(user?.uid, verificationAttempt, consentPending) {
                if (user == null || consentPending) return@LaunchedEffect
                try {
                    val isGoogle = withTimeoutOrNull(15_000) { user.hasVerifiedGoogleSession() }
                    if (isGoogle == null) {
                        verificationError = ProfileSyncFailure.NETWORK
                        return@LaunchedEffect
                    }
                    if (Firebase.auth.currentUser?.uid == user.uid) {
                        if (!isGoogle) Firebase.auth.signOut() else {
                            val consent = withTimeoutOrNull(15_000) { user.hasActiveElectronicConsent() }
                            if (Firebase.auth.currentUser?.uid == user.uid) {
                                if (consent == true) verified = true else verificationError = ProfileSyncFailure.NETWORK
                            }
                        }
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    verificationError = ProfileSyncFailure.from(error)
                }
            }

            MentiTheme(accessibility = accessibility) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    if (user == null || consentPending) {
                        AuthScreen(onAuthSuccess = {})
                    } else if (!verified) {
                        val scope = rememberCoroutineScope()
                        val context = LocalContext.current
                        val credentials = remember(context) { CredentialManager.create(context) }
                        Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.Center) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                val failure = verificationError
                                Text(failure?.message ?: "Verificando sesión…", textAlign = TextAlign.Center)
                                if (failure != null && failure != ProfileSyncFailure.AUTH) {
                                    TextButton(onClick = { verificationAttempt++ }) { Text("Reintentar") }
                                }
                                TextButton(onClick = { signOutUser(credentials, scope) }) { Text("Cambiar cuenta") }
                            }
                        }
                    } else {
                        key(user.uid) {
                            AuthenticatedMentiApp(
                                currentUserId = user.uid,
                                accountOwner = accountOwner,
                                accessibility = accessibility,
                                a11yPrefs = a11yPrefs
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedMentiApp(
    currentUserId: String,
    accountOwner: ViewModelStoreOwner,
    accessibility: AccessibilitySettings,
    a11yPrefs: AccessibilityPreferences
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var signingOut by remember { mutableStateOf(false) }
    val changeAccount: () -> Unit = {
        if (!signingOut) {
            signingOut = true
            signOutUser(credentialManager, scope)
        }
    }

    val viewModel: MentiViewModel = viewModel(
        viewModelStoreOwner = accountOwner,
        factory = viewModelFactory {
            initializer {
                val app = context.applicationContext
                MentiViewModel(
                    repository = MentiFirestoreRepository(app, currentUserId),
                    aiRepository = GeminiAiRepository(
                        accountUid = currentUserId,
                        gateway = BuildConfig.KIANI_AI_GATEWAY_URL.takeIf { it.isNotBlank() }
                            ?.let { KianiHttpsLearningGateway(it, currentUserId) }
                    ),
                    currentUserId = currentUserId,
                    sessionRecoveryStore = SessionRecoveryStore(app.applicationContext)
                )
            }
        }
    )

    val enrollmentRepository = remember(context, currentUserId) { MentiFirestoreRepository(context.applicationContext, currentUserId) }
    val onboardingSaving by viewModel.onboardingSaving.collectAsStateWithLifecycle()
    val registrationNotice by viewModel.registrationNotice.collectAsStateWithLifecycle()
    val dashboardSync by viewModel.dashboardState.collectAsStateWithLifecycle()
    val diagnosticState by viewModel.diagnosticState.collectAsStateWithLifecycle()
    val lessonState by viewModel.lessonState.collectAsStateWithLifecycle()
    val minigameState by viewModel.minigameState.collectAsStateWithLifecycle()
    val generatingTopics by viewModel.generatingTopics.collectAsStateWithLifecycle()
    val surpriseDismissed by viewModel.surpriseDismissed.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    var retakingTest by rememberSaveable { mutableStateOf(false) }
    var editingRegistration by rememberSaveable { mutableStateOf(false) }
    var enrollmentSaving by remember { mutableStateOf(false) }
    var enrollmentNotice by remember { mutableStateOf<String?>(null) }
    var enrollmentGrade by remember(currentUserId) { mutableStateOf<String?>(null) }
    var enrollmentChecked by remember(currentUserId) { mutableStateOf(false) }
    var enrollmentAttempt by remember(currentUserId) { mutableStateOf(0) }
    LaunchedEffect(currentUserId, enrollmentAttempt) {
        enrollmentChecked = false
        enrollmentGrade = null
        try {
            val receipt = withTimeoutOrNull(15_000) {
                FirebaseFirestore.getInstance().collection("basicEnrollments").document(currentUserId).get(Source.SERVER).await()
            }
            if (receipt != null) {
                enrollmentGrade = receipt.getString("grade")
                enrollmentChecked = true
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            enrollmentChecked = false
        }
    }
    if (signingOut) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Cerrando sesión…")
        }
        return
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        val message = snackbarMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.consumeSnackbar()
        }
    }

    val sync = dashboardSync
    if (sync is SyncState.Error && sync.failure == ProfileSyncFailure.AUTH) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Button(onClick = changeAccount) { Text("Volver a iniciar sesión") }
        }
        return
    }
    run {
            val data = classicDashboard(sync)
            val profile = data.profile
            val pet = data.pet

            // Minimal synchronized educational enrollment, without collecting unused personal data.
            if (profile == null && enrollmentChecked && (enrollmentGrade == null || editingRegistration)) {
                Column(Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Tu nivel educativo", style = MaterialTheme.typography.headlineLarge)
                    Text("Tu matrícula se guarda en tu cuenta de Google. No necesitas aprobación manual.")
                    if (enrollmentGrade != null) Text("Nivel registrado: ${EducationLevels.label(enrollmentGrade!!)}")
                    else EducationLevels.labels.forEach { (grade, label) ->
                        Button(enabled = !enrollmentSaving, onClick = {
                            enrollmentSaving = true
                            enrollmentNotice = null
                            scope.launch {
                                try {
                                    val saved = withTimeoutOrNull(20_000) { enrollmentRepository.saveBasicEnrollment(grade).getOrThrow() }
                                    if (saved == null) enrollmentNotice = "No pudimos confirmar tu matrícula. Reintenta."
                                    else { enrollmentGrade = saved; editingRegistration = false }
                                } catch (e: CancellationException) { throw e }
                                catch (_: Exception) { enrollmentNotice = "No pudimos confirmar tu matrícula. Reintenta." }
                                finally { enrollmentSaving = false }
                            }
                        }, modifier = Modifier.fillMaxWidth()) { Text(label) }
                    }
                    enrollmentNotice?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    if (enrollmentGrade != null) TextButton(onClick = { editingRegistration = false }) { Text("Volver a Inicio") }
                    TextButton(onClick = changeAccount) { Text("Cambiar cuenta") }
                }
                return
            }

            // 1. Onboarding Gate
            if (profile != null && sync is SyncState.Ready && shouldShowRegistration(profile, editingRegistration)) {
                Column(Modifier.fillMaxSize()) {
                    TextButton(onClick = { editingRegistration = false }) { Text("Volver a Inicio") }
                    Box(Modifier.weight(1f)) {
                OnboardingScreen(
                    hapticsEnabled = accessibility.hapticsEnabled,
                    submitting = onboardingSaving || enrollmentSaving,
                    saveError = enrollmentNotice ?: registrationNotice,
                    onChangeAccount = changeAccount,
                    draft = profile,
                    onComplete = { nick, age, gender, grade ->
                        viewModel.completeOnboarding(nick, age, gender, grade)
                    }
                )
                    }
                }
                return
            }

            // 2. Viral Adaptive Learning Test Gate (initial or retake)
            if (profile != null && profile.entryStep(retakingTest) == ClassicEntry.DIAGNOSTIC) {
                if (retakingTest && diagnosticState.completedAnalysis != null) {
                    retakingTest = false
                } else {
                    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            TextButton(onClick = changeAccount) { Text("Cambiar cuenta") }
                        }
                        Box(Modifier.weight(1f)) {
                            LearningTestScreen(
                                state = diagnosticState,
                                hapticsEnabled = accessibility.hapticsEnabled,
                                onStart = { viewModel.startOrResumeDiagnosticTest(forceRestart = retakingTest) },
                                onSelectOption = { viewModel.submitDiagnosticAnswer(it) },
                                onRetry = { viewModel.retryDiagnosticStep() }
                            )
                        }
                    }
                    return
                }
            }

            val mochiCareFeedback by viewModel.mochiCareFeedback.collectAsStateWithLifecycle()
            KianiMainShell(
                data = data,
                pet = pet,
                lessonState = lessonState,
                minigameState = minigameState,
                accessibility = accessibility,
                generatingTopics = generatingTopics,
                surpriseDismissed = surpriseDismissed,
                snackbarHostState = snackbarHostState,
                onGenerateTopics = { input, onDone ->
                    viewModel.generateLearningPathForTopics(input, onDone)
                },
                onStartLesson = { topic, idx, type ->
                    viewModel.startLessonOrAssessment(topic, idx, type)
                },
                onStartMinigame = { topic -> viewModel.startAdaptiveMinigame(topic) },
                onDeleteTopic = { id -> viewModel.deleteTopic(id) },
                onDismissEvolution = { viewModel.dismissEvolutionBanner() },
                onPostponeSurprise = { viewModel.postponeSurpriseChallenge() },
                onBeginLessonActivities = { viewModel.beginLessonActivities() },
                onRequestLessonHint = { viewModel.requestLessonHint() },
                onToggleAlternativeExample = { viewModel.toggleAlternativeExample() },
                onEvaluateOpenAnswer = { viewModel.evaluateOpenActivityAnswer(it) },
                onAdvanceLessonActivity = { right, scoreFrac, weak ->
                    viewModel.advanceLessonActivity(right, scoreFrac, weak)
                },
                onCloseLesson = { viewModel.clearLessonSession() },
                onAdvanceMinigameRound = { won -> viewModel.advanceMinigameRound(won) },
                onCloseMinigame = { viewModel.clearMinigame() },
                onCareForPet = { action, item -> viewModel.careForPet(action, item) },
                onBuyShopItem = { item -> viewModel.buyShopItem(item) },
                onEquipItem = { item -> viewModel.equipItem(item) },
                mochiCareFeedback = mochiCareFeedback,
                onMochiClipComplete = viewModel::onMochiAnimationCompleted,
                onOpenMochi3d = if (remember(context) { Mochi3dConnection.available(context) }) {
                    { Mochi3dConnection.open(context, scope, viewModel) }
                } else null,
                onSetThemeMode = { mode -> scope.launch { a11yPrefs.setThemeMode(mode) } },
                onSetHighContrast = { enabled -> scope.launch { a11yPrefs.setHighContrast(enabled) } },
                onSetFontStyle = { style -> scope.launch { a11yPrefs.setFontStyle(style) } },
                onSetFontScale = { scale -> scope.launch { a11yPrefs.setFontScale(scale) } },
                onSetHaptics = { enabled -> scope.launch { a11yPrefs.setHapticsEnabled(enabled) } },
                onSetAccentTheme = { theme -> scope.launch { a11yPrefs.setAccentTheme(theme) } },
                onSaveProfileSettings = { nick, grade, goal, pass ->
                    viewModel.updateSettings(nick, grade, goal, pass)
                },
                onRetakeTest = {
                    retakingTest = true
                    viewModel.startOrResumeDiagnosticTest(forceRestart = true)
                },
                onRetrySync = { viewModel.retrySync(); enrollmentAttempt++ },
                onHatchMochi = viewModel::hatchCompanionEgg,
                onSignOut = changeAccount,
                onConfigureRegistration = { editingRegistration = true },
                enrollmentGrade = enrollmentGrade,
                basicSyncMessage = when (sync) {
                    is SyncState.Loading -> "Sincronizando perfil…"
                    is SyncState.Error -> sync.failure.message
                    is SyncState.Ready -> if (profile != null) null else enrollmentGrade?.let { "Matrícula sincronizada · ${EducationLevels.label(it)}" } ?: if (enrollmentChecked) null else "No se ha confirmado la matrícula. Reintenta la sincronización."
                }
            )
    }
}

internal fun classicDashboard(sync: SyncState<DashboardData>): DashboardData =
    (sync as? SyncState.Ready)?.data ?: DashboardData()

internal fun shouldShowRegistration(profile: StudentProfile?, requested: Boolean): Boolean =
    requested && profile?.onboardingCompleted != true

internal enum class ClassicEntry { REGISTRATION, DIAGNOSTIC, HOME }

internal fun StudentProfile?.entryStep(retakingTest: Boolean = false): ClassicEntry = when {
    this?.onboardingCompleted != true -> ClassicEntry.REGISTRATION
    !testCompleted || retakingTest -> ClassicEntry.DIAGNOSTIC
    else -> ClassicEntry.HOME
}

/**
 * Main authenticated 5-tab navigation shell.
 * Keeps [NavHost] and [navController] mounted beneath full-screen overlays (LessonPlayer, Minigame) so opening and closing an overlay never destroys tab selection or saved screen state.
 */
@Composable
internal fun KianiMainShell(
    data: DashboardData,
    pet: VirtualPet?,
    lessonState: LessonSessionUiState,
    minigameState: MinigameUiState,
    accessibility: AccessibilitySettings,
    generatingTopics: Boolean,
    surpriseDismissed: Boolean,
    snackbarHostState: SnackbarHostState,
    onGenerateTopics: (String, () -> Unit) -> Unit,
    onStartLesson: (LearningTopic, Int, EvaluationType) -> Unit,
    onStartMinigame: (LearningTopic) -> Unit,
    onDeleteTopic: (String) -> Unit,
    onDismissEvolution: () -> Unit,
    onPostponeSurprise: () -> Unit,
    onBeginLessonActivities: () -> Unit,
    onRequestLessonHint: () -> Unit,
    onToggleAlternativeExample: () -> Unit,
    onEvaluateOpenAnswer: (String) -> Unit,
    onAdvanceLessonActivity: (Boolean, Double, String?) -> Unit,
    onCloseLesson: () -> Unit,
    onAdvanceMinigameRound: (Boolean) -> Unit,
    onCloseMinigame: () -> Unit,
    onCareForPet: (String, InventoryItem?) -> Unit,
    onBuyShopItem: (ShopItem) -> Unit,
    onEquipItem: (InventoryItem) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetHighContrast: (Boolean) -> Unit,
    onSetFontStyle: (FontStyleOption) -> Unit,
    onSetFontScale: (Float) -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    onSetAccentTheme: (String) -> Unit,
    onSaveProfileSettings: (String, String, Int, Double) -> Unit,
    onRetakeTest: () -> Unit,
    onSignOut: () -> Unit,
    onRetrySync: () -> Unit = {},
    onOpenMochi3d: (() -> Unit)? = null,
    onHatchMochi: (String) -> Unit = {},
    mochiCareFeedback: MochiCareFeedback? = null,
    onMochiClipComplete: (Long) -> Unit = {},
    onConfigureRegistration: () -> Unit = {},
    basicSyncMessage: String? = null,
    enrollmentGrade: String? = null
) {
    val profile = data.profile?.takeIf { it.onboardingCompleted }
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_HOME

    var petReturnRoute by rememberSaveable { mutableStateOf(ROUTE_HOME) }
    fun navigateToTab(route: String) {
        val from = navController.currentDestination?.route ?: ROUTE_HOME
        if (from == route) return
        if (route == ROUTE_PET) petReturnRoute = from
        navController.navigate(route) {
            popUpTo(ROUTE_HOME) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val showLessonOverlay = lessonState.loading || lessonState.lesson != null ||
        lessonState.error != null || lessonState.outcome != null
    val showMinigameOverlay = !showLessonOverlay && (minigameState.loading || minigameState.game != null ||
        minigameState.error != null || minigameState.outcome != null)

    Box(modifier = Modifier.fillMaxSize()) {
        // Base layer: Adaptive 5-Tab Shell (stays mounted to preserve tab & screen state across overlays)
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 680.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars,
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            MainTab.entries.forEach { tab ->
                                val selected = currentRoute == tab.route || (currentRoute == ROUTE_PROGRESS && tab.route == ROUTE_PROFILE)
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    modifier = Modifier.testTag("nav_tab_${tab.route}")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            MainTab.entries.forEach { tab ->
                                val selected = currentRoute == tab.route || (currentRoute == ROUTE_PROGRESS && tab.route == ROUTE_PROFILE)
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    modifier = Modifier.testTag("nav_rail_${tab.route}")
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_HOME,
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 720.dp)
                        ) {
                            composable(ROUTE_HOME) {
                                if (profile == null) {
                                    BasicClassicPanel("Inicio", basicSyncMessage ?: "Configura tu perfil cuando dispongas de la autorización necesaria.", onConfigureRegistration, onSignOut, onRetrySync, { navigateToTab(ROUTE_LEARN) })
                                } else HomeScreen(
                                    data = data,
                                    generatingTopics = generatingTopics,
                                    surpriseDismissed = surpriseDismissed,
                                    onGenerateTopics = { input ->
                                        onGenerateTopics(input) {
                                            navigateToTab(ROUTE_LEARN)
                                        }
                                    },
                                    onOpenPetWorld = { navigateToTab(ROUTE_PET) },
                                    onOpenProgress = { navigateToTab(ROUTE_PROGRESS) },
                                    onStartLesson = onStartLesson,
                                    onStartMinigame = onStartMinigame,
                                    onDismissEvolution = onDismissEvolution,
                                    onPostponeSurprise = onPostponeSurprise,
                                    onRetrySync = onRetrySync
                                )
                            }

                            composable(ROUTE_LEARN) {
                                if (profile == null) {
                                    com.example.ui.screens.DiagnosticBankLab(onClose = { navigateToTab(ROUTE_HOME) }, profileId = "", persistReading = false, educationGrade = enrollmentGrade)
                                } else LearnScreen(
                                    data = data,
                                    onStartLesson = onStartLesson,
                                    onStartMinigame = onStartMinigame,
                                    onDeleteTopic = onDeleteTopic,
                                    onOpenPetWorld = { navigateToTab(ROUTE_PET) },
                                    onGoHomeToAddTopics = { navigateToTab(ROUTE_HOME) }
                                )
                            }

                            composable(ROUTE_PET) {
                                if (profile == null) {
                                    BasicClassicPanel("Mochi", "El estado de Mochi requiere un perfil autorizado.", onConfigureRegistration, onSignOut)
                                } else if (data.pet == null) {
                                    Column(
                                        Modifier.fillMaxSize().padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text("Mochi todavía no está disponible.")
                                        TextButton(onClick = onRetrySync) { Text("Reintentar sincronización") }
                                    }
                                } else if (!data.pet.hatched) {
                                    ProfileRevealAndHatchScreen(
                                        profile = profile,
                                        hapticsEnabled = accessibility.hapticsEnabled,
                                        onHatchComplete = onHatchMochi
                                    )
                                } else {
                                    PetWorldScreen(
                                        data = data,
                                        onCareAction = onCareForPet,
                                        onBuyItem = onBuyShopItem,
                                        onEquipItem = onEquipItem,
                                        onLaunchMinigame = onStartMinigame,
                                        onBack = { navigateToTab(petReturnRoute) },
                                        onOpenMochi3d = onOpenMochi3d,
                                        mochiCareFeedback = mochiCareFeedback,
                                        onMochiClipComplete = onMochiClipComplete
                                    )
                                }
                            }


                            composable(ROUTE_PROGRESS) {
                                if (profile == null) BasicClassicPanel("Progreso", "La sincronización requiere un perfil autorizado.", onConfigureRegistration, onSignOut)
                                else ProgressScreen(data = data)
                            }

                            composable(ROUTE_PROFILE) {
                                if (profile == null) {
                                    BasicClassicPanel("Perfil", basicSyncMessage ?: "Completa tu registro cuando dispongas de autorización.", onConfigureRegistration, onSignOut, onRetrySync)
                                } else ProfileScreen(
                                    data = data,
                                    accessibility = accessibility,
                                    onSetThemeMode = onSetThemeMode,
                                    onSetHighContrast = onSetHighContrast,
                                    onSetFontStyle = onSetFontStyle,
                                    onSetFontScale = onSetFontScale,
                                    onSetHaptics = onSetHaptics,
                                    onSetAccentTheme = onSetAccentTheme,
                                    onSaveProfileSettings = onSaveProfileSettings,
                                    onOpenProgress = { navigateToTab(ROUTE_PROGRESS) },
                                    onRetakeTest = onRetakeTest,
                                    onSignOut = onSignOut
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top Layer: Full-screen Active Overlays (preserving NavHost state underneath)
        if (profile != null && showLessonOverlay) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                LessonPlayerScreen(
                    state = lessonState,
                    pet = pet,
                    extraHintsAvailable = profile.extraHints,
                    passingGrade = profile.passingGrade,
                    hapticsEnabled = accessibility.hapticsEnabled,
                    onBeginActivities = onBeginLessonActivities,
                    onRequestHint = onRequestLessonHint,
                    onToggleAlternativeExample = onToggleAlternativeExample,
                    onEvaluateOpenAnswer = onEvaluateOpenAnswer,
                    onAdvanceActivity = onAdvanceLessonActivity,
                    onClose = onCloseLesson
                )
            }
        } else if (profile != null && showMinigameOverlay) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
                MinigameScreen(
                    state = minigameState,
                    pet = pet,
                    passingGrade = profile.passingGrade,
                    hapticsEnabled = accessibility.hapticsEnabled,
                    onAdvanceRound = onAdvanceMinigameRound,
                    onClose = onCloseMinigame
                )
            }
        }
    }
}

@Composable
private fun BasicClassicPanel(title: String, message: String, onConfigure: () -> Unit, onSignOut: () -> Unit, onRetry: (() -> Unit)? = null, onLearn: (() -> Unit)? = null) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(title, style = MaterialTheme.typography.headlineLarge)
        Text(message)
        if (onLearn != null) Button(onClick = onLearn) { Text("Explorar clases y manga") }
        if (onRetry != null) TextButton(onClick = onRetry) { Text("Reintentar sincronización") }
        Button(onClick = onConfigure, modifier = Modifier.testTag("configure_registration")) { Text("Configurar perfil") }
        TextButton(onClick = onSignOut) { Text("Cambiar cuenta") }
    }
}

```

## app/src/main/java/com/example/data/repository/MentiFirestoreRepository.kt
Blob 719760442c37047a21b3d264bad8722ddec938a3
```
package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.CoinTransaction
import com.example.data.model.DailyMissionsCatalog
import com.example.data.model.EvaluationRecord
import com.example.data.model.EvaluationType
import com.example.data.model.InventoryItem
import com.example.data.model.LearningApproach
import com.example.data.model.LearningProfileAnalysis
import com.example.data.model.LearningTopic
import com.example.data.model.MasteryStatus
import com.example.data.model.OrganizedTopicDraft
import com.example.data.model.PetStage
import com.example.data.model.ShopCatalog
import com.example.data.model.ShopCategory
import com.example.data.model.ShopItem
import com.example.data.model.EducationLevels
import com.example.data.model.StudentProfile
import com.example.data.model.VirtualPet
import com.example.data.resilience.EduCoinLedgerGuard
import com.example.data.security.MinorRegistrationAuthorizationRequired
import com.example.data.security.PrivacySanitizer
import com.example.data.security.RegistrationPolicy
import com.example.firebase.hasGoogleIdentity
import com.example.domain.pedagogy.PedagogicalStrategy
import com.example.domain.pedagogy.SubjectCurriculumCatalog
import com.example.domain.pet.MochiEmotionalState
import com.example.domain.pet.MochiPetEngine
import com.example.domain.pet.MochiStateTransition
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class AssessmentOutcome(
    val grade: Double,
    val passed: Boolean,
    val coinsEarned: Long,
    val xpEarned: Long,
    val rewardDetails: List<String>,
    val newMasteryStatus: MasteryStatus,
    val nextReviewDays: Int,
    val streakUpdatedTo: Long,
    val petEvolvedTo: PetStage?
)

class MentiFirestoreRepository private constructor(
    private val db: FirebaseFirestore,
    private val accountUid: String,
    private val purchaseAttempts: android.content.SharedPreferences,
    private val auth: FirebaseAuth = Firebase.auth
) {
    @Volatile private var profileRequiresServerSnapshot = false

    constructor(context: Context, accountUid: String) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        accountUid = accountUid,
        purchaseAttempts = context.applicationContext.getSharedPreferences("kiani_koin_attempts", Context.MODE_PRIVATE)
    )

    private fun requireUserId(): String {
        return auth.currentUser?.takeIf { it.uid == accountUid && it.hasGoogleIdentity() }?.uid
            ?: throw FirebaseFirestoreException(
                "No Google session for the current account.",
                FirebaseFirestoreException.Code.UNAUTHENTICATED
            )
    }

    private fun todayDateString(): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(Date())
    }

    private fun yesterdayDateString(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return sdf.format(cal.time)
    }

    private fun sanitizeDocId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(110)
        return cleaned.ifBlank { "doc_${UUID.randomUUID().toString().replace("-", "").take(12)}" }
    }

    // --- REALTIME OBSERVATION FLOWS ---

    fun observeProfile(userId: String): Flow<StudentProfile?> = flow {
        check(userId == requireUserId()) { "El perfil pertenece a otra cuenta." }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots(MetadataChanges.INCLUDE)
                .filter { snapshot ->
                    val fromCache = snapshot.metadata.isFromCache
                    !snapshot.metadata.hasPendingWrites() &&
                        (!fromCache || (snapshot.exists() && !profileRequiresServerSnapshot))
                }
                .map { snap ->
                    requireUserId()
                    if (!snap.metadata.isFromCache) profileRequiresServerSnapshot = false
                    if (snap.exists()) {
                        snap.toObject(StudentProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.also { check(it.userId == userId) { "El perfil pertenece a otra cuenta." } }
                            ?.let { if (snap.getLong("koinPolicy") == 1L) it else it.copy(eduCoins = 0L) }
                    } else null
                }
                .withFirstProfileDeadline()
                .catch { error ->
                    val code = (error as? FirebaseFirestoreException)?.code
                    if (code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
                        code == FirebaseFirestoreException.Code.UNAUTHENTICATED
                    ) profileRequiresServerSnapshot = true
                    logStreamErrorIfSignedIn(error, userId, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observePet(userId: String): Flow<VirtualPet?> = flow {
        check(userId == requireUserId()) { "El perfil pertenece a otra cuenta." }
        val path = "users/$userId/pets/companion"
        emitAll(
            db.collection("users").document(userId)
                .collection("pets").document("companion")
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(VirtualPet::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logStreamErrorIfSignedIn(error, userId, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeTopics(userId: String): Flow<List<LearningTopic>> = flow {
        check(userId == requireUserId()) { "El perfil pertenece a otra cuenta." }
        val path = "users/$userId/topics"
        emitAll(
            db.collection("users").document(userId)
                .collection("topics")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LearningTopic::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logStreamErrorIfSignedIn(error, userId, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeEvaluations(userId: String): Flow<List<EvaluationRecord>> = flow {
        check(userId == requireUserId()) { "El perfil pertenece a otra cuenta." }
        val path = "users/$userId/evaluations"
        emitAll(
            db.collection("users").document(userId)
                .collection("evaluations")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { snap ->
                    snap.toObjects(EvaluationRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamErrorIfSignedIn(error, userId, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeTransactions(userId: String): Flow<List<CoinTransaction>> = flow {
        check(userId == requireUserId()) { "El perfil pertenece a otra cuenta." }
        val path = "users/$userId/transactions"
        emitAll(
            db.collection("users").document(userId)
                .collection("transactions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { snap ->
                    snap.documents.filter { it.getBoolean("koinVerified") == true }
                        .mapNotNull { it.toObject(CoinTransaction::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                }
                .catch { error ->
                    logStreamErrorIfSignedIn(error, userId, OperationType.LIST, path)
                    throw error
                }
        )
    }

    fun observeInventory(userId: String): Flow<List<InventoryItem>> = flow {
        check(userId == requireUserId()) { "El perfil pertenece a otra cuenta." }
        val path = "users/$userId/inventory"
        emitAll(
            db.collection("users").document(userId)
                .collection("inventory")
                .snapshots()
                .map { snap ->
                    snap.documents.filter { it.getBoolean("koinVerified") == true }
                        .mapNotNull { it.toObject(InventoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                }
                .catch { error ->
                    logStreamErrorIfSignedIn(error, userId, OperationType.LIST, path)
                    throw error
                }
        )
    }

    private fun logStreamErrorIfSignedIn(
        error: Throwable,
        userId: String,
        op: OperationType,
        path: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    // --- ONBOARDING & LEARNING PROFILE ---

    // Basic enrollment is separate from privileged profile and AI eligibility.
    suspend fun saveBasicEnrollment(grade: String): Result<String> {
        return try {
            val uid = requireUserId()
            val safeGrade = EducationLevels.requireValid(grade)
            val ref = db.collection("basicEnrollments").document(uid)
            val savedGrade = db.runTransaction { transaction ->
                check(requireUserId() == uid)
                val snapshot = transaction.get(ref)
                if (snapshot.exists()) {
                    EducationLevels.requireValid(requireNotNull(snapshot.getString("grade")))
                } else {
                    transaction.set(ref, mapOf("grade" to safeGrade, "createdAt" to FieldValue.serverTimestamp()))
                    safeGrade
                }
            }.await()
            check(requireUserId() == uid)
            Result.success(savedGrade)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveOnboardingProfile(
        nickname: String,
        age: Int,
        gender: String,
        grade: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid"
        return try {
            val cleanNick = requireNotNull(RegistrationPolicy.nickname(nickname)) { "Escribe un apodo sin datos de contacto." }
            require(RegistrationPolicy.validAge(age)) { "Edad fuera del rango admitido." }
            if (age < RegistrationPolicy.MIN_ADULT_AGE) {
                val user = auth.currentUser?.takeIf { it.uid == uid } ?: throw MinorRegistrationAuthorizationRequired()
                var token = user.getIdToken(false).await()
                requireUserId()
                if (token.signInProvider == RegistrationPolicy.GOOGLE_PROVIDER &&
                    token.claims[RegistrationPolicy.MINOR_REGISTRATION_CLAIM] != true
                ) token = user.getIdToken(true).await()
                requireUserId()
                if (token.signInProvider != RegistrationPolicy.GOOGLE_PROVIDER ||
                    token.claims[RegistrationPolicy.MINOR_REGISTRATION_CLAIM] != true
                ) throw MinorRegistrationAuthorizationRequired()
            }
            val safeAge = age.toLong()
            val safeGender = gender.takeIf { it in RegistrationPolicy.genders } ?: RegistrationPolicy.PRIVATE_GENDER
            val safeGrade = EducationLevels.requireValid(grade)
            val docRef = db.collection("users").document(uid)
            db.runTransaction { transaction ->
            requireUserId()
            val snap = transaction.get(docRef)
            if (snap.exists()) {
                if (snap.getBoolean("onboardingCompleted") == true) return@runTransaction Unit
                transaction.update(docRef,
                    mapOf(
                        "nickname" to cleanNick,
                        "age" to safeAge,
                        "gender" to safeGender,
                        "grade" to safeGrade,
                        "onboardingCompleted" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                val today = todayDateString()
                val initialScores = LearningApproach.entries.associate { it.key to 50L }
                transaction.set(docRef,
                    mapOf(
                        "userId" to uid,
                        "nickname" to cleanNick,
                        "age" to safeAge,
                        "gender" to safeGender,
                        "grade" to safeGrade,
                        "onboardingCompleted" to true,
                        "testCompleted" to false,
                        "primaryApproach" to LearningApproach.EXPERIENCIAL.key,
                        "secondaryApproaches" to listOf(LearningApproach.ACTIVO.key),
                        "approachScores" to initialScores,
                        "strengths" to emptyList<String>(),
                        "strategies" to emptyList<String>(),
                        "profileExplanation" to "",
                        "confidencePercent" to 0L,
                        "evolutionNotice" to "",
                        "xp" to 0L,
                        "level" to 1L,
                        "eduCoins" to 0L,
                        "koinPolicy" to 1L,
                        "streakDays" to 0L,
                        "longestStreak" to 0L,
                        "streakProtectors" to 0L,
                        "xpMultiplierRemaining" to 0L,
                        "extraHints" to 2L,
                        "dailyGoalLessons" to 2L,
                        "dailyLessonsCompleted" to 0L,
                        "lastActiveDate" to "",
                        "activeDates" to emptyList<String>(),
                        "passingGrade" to 3.0,
                        "unlockedBadges" to emptyList<String>(),
                        "completedMissionsDate" to today,
                        "completedMissionIds" to emptyList<String>(),
                        "claimedStreakMilestones" to emptyList<Long>(),
                        "strategyEvidenceScores" to PedagogicalStrategy.entries.associate { it.key to 52L },
                        "subjectStrategyMap" to emptyMap<String, String>(),
                        "stagnationAlertTopicId" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            Unit
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun saveLearningTestResultsAndCreateEgg(
        analysis: LearningProfileAnalysis,
        existingProfile: StudentProfile?
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val userPath = "users/$uid"
        return try {
            val safePrimary = LearningApproach.fromKey(analysis.primaryApproach).key
            val safeSecondary = analysis.secondaryApproaches
                .map { LearningApproach.fromKey(it).key }
                .distinct()
                .filter { it != safePrimary }
                .take(4)
            val safeScores = analysis.approachScores.entries
                .take(12)
                .associate { (k, v) -> LearningApproach.fromKey(k).key to v.coerceIn(0L, 100L) }
                .ifEmpty { mapOf(safePrimary to 82L) }
            val safeStrengths = analysis.strengths.map { it.take(160) }.take(6)
            val safeStrategies = analysis.strategies.map { it.take(160) }.take(6)
            val safeExplanation = analysis.explanation.take(1400)
            val safeConfidence = analysis.confidencePercent.coerceIn(50L, 98L)

            db.collection("users").document(uid).update(
                mapOf(
                    "testCompleted" to true,
                    "primaryApproach" to safePrimary,
                    "secondaryApproaches" to safeSecondary,
                    "approachScores" to safeScores,
                    "strengths" to safeStrengths,
                    "strategies" to safeStrategies,
                    "profileExplanation" to safeExplanation,
                    "confidencePercent" to safeConfidence,
                    "evolutionNotice" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Award welcome badge "primer_paso" if not yet unlocked
            val currentBadges = existingProfile?.unlockedBadges ?: emptyList()
            if ("primer_paso" !in currentBadges) {
                db.collection("users").document(uid).update(
                    mapOf(
                        "unlockedBadges" to (currentBadges + "primer_paso").distinct().take(50),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            // Create mysterious mochi pet egg with random initial name ("Yuls" or "Kiani") if not yet created
            val petRef = db.collection("users").document(uid).collection("pets").document("companion")
            val petSnap = petRef.get().await()
            if (!petSnap.exists()) {
                val initialMochiName = MochiPetEngine.pickInitialPetName()
                petRef.set(
                    mapOf(
                        "userId" to uid,
                        "name" to initialMochiName,
                        "hatched" to false,
                        "stage" to PetStage.HUEVO.key,
                        "emotionalState" to MochiEmotionalState.CURIOSO.key,
                        "food" to 85L,
                        "happiness" to 90L,
                        "energy" to 90L,
                        "hygiene" to 95L,
                        "fitness" to 70L,
                        "education" to 75L,
                        "rest" to 90L,
                        "affection" to 90L,
                        "intelligence" to 12L,
                        "strength" to 10L,
                        "creativity" to 12L,
                        "agility" to 10L,
                        "curiosity" to 16L,
                        "petXp" to 0L,
                        "giftCount" to 0L,
                        "lastVisitEpochMs" to System.currentTimeMillis(),
                        "equippedSkin" to "skin_default",
                        "equippedOutfit" to "",
                        "equippedAccessory" to "",
                        "equippedDecor" to "",
                        "houseExpanded" to false,
                        "unlockedAnimations" to listOf("saludo"),
                        "lastDialogue" to "¡Algo suavecito late dentro del huevo! Toca para conocer a tu compañero mochi ($initialMochiName).",
                        "memories" to listOf("Apareció tras descubrir tu enfoque ${LearningApproach.fromKey(safePrimary).shortTitle}."),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, userPath)
            Result.failure(e)
        }
    }

    suspend fun hatchPet(petName: String, studentNickname: String): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/pets/companion"
        return try {
            val cleanName = MochiPetEngine.normalizePetName(petName)
            val safeStudent = PrivacySanitizer.sanitizeNickname(studentNickname)
            val greeting = "¡Hola $safeStudent! Soy $cleanName, tu compañero mochi. ¡Hoy empieza nuestra aventura aprendiendo juntos!"
            db.collection("users").document(uid)
                .collection("pets").document("companion")
                .update(
                    mapOf(
                        "name" to cleanName,
                        "hatched" to true,
                        "stage" to PetStage.BEBE.key,
                        "emotionalState" to MochiEmotionalState.RADIANTE.key,
                        "lastVisitEpochMs" to System.currentTimeMillis(),
                        "lastDialogue" to greeting.take(580),
                        "memories" to listOf("Nació como mochi con el nombre $cleanName junto a $safeStudent."),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(cleanName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun renamePet(newName: String): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/pets/companion"
        return try {
            val cleanName = MochiPetEngine.normalizePetName(newName)
            db.collection("users").document(uid)
                .collection("pets").document("companion")
                .update(
                    mapOf(
                        "name" to cleanName,
                        "lastDialogue" to "¡Me encanta mi nuevo nombre, $cleanName!",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(cleanName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun persistGentlePetReturn(transition: MochiStateTransition): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/pets/companion"
        val pet = transition.updatedPet
        return try {
            db.collection("users").document(uid)
                .collection("pets").document("companion")
                .update(
                    mapOf(
                        "emotionalState" to transition.emotionalState.key,
                        "food" to pet.food,
                        "hygiene" to pet.hygiene,
                        "rest" to pet.rest,
                        "energy" to pet.energy,
                        "lastVisitEpochMs" to pet.lastVisitEpochMs,
                        "lastDialogue" to pet.lastDialogue.take(580),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileSettings(
        nickname: String,
        grade: String,
        dailyGoalLessons: Int,
        passingGrade: Double
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid"
        return try {
            val cleanNick = requireNotNull(RegistrationPolicy.nickname(nickname)) { "Escribe un apodo sin datos de contacto." }
            val safeGrade = EducationLevels.requireValid(grade)
            val safeGoal = dailyGoalLessons.coerceIn(1, 20).toLong()
            val safePassing = passingGrade.coerceIn(1.0, 5.0)
            db.collection("users").document(uid).update(
                mapOf(
                    "nickname" to cleanNick,
                    "grade" to safeGrade,
                    "dailyGoalLessons" to safeGoal,
                    "passingGrade" to safePassing,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun dismissEvolutionNotice(): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid"
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "evolutionNotice" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- TOPICS & PERSONALIZED LEARNING PATHS ---

    suspend fun createTopicsFromDrafts(drafts: List<OrganizedTopicDraft>): Result<List<String>> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val basePath = "users/$uid/topics"
        return try {
            val createdIds = mutableListOf<String>()
            for (draft in drafts.take(6)) {
                val docRef = db.collection("users").document(uid).collection("topics").document()
                val lessonTitles = draft.lessonTitles
                    .map { it.trim().take(100) }
                    .filter { it.isNotBlank() }
                    .take(6)
                    .ifEmpty { listOf("Fundamentos clave", "Práctica guiada", "Aplicación cotidiana", "Reto integrador") }

                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "title" to draft.title.trim().take(115).ifBlank { "Tema de estudio" },
                        "subject" to draft.subject.trim().take(55).ifBlank { "General" },
                        "summary" to draft.summary.trim().take(580),
                        "masteryStatus" to MasteryStatus.NO_ESTUDIADO.key,
                        "recommendedApproach" to LearningApproach.fromKey(draft.recommendedApproach).key,
                        "totalLessons" to lessonTitles.size.toLong(),
                        "completedLessons" to 0L,
                        "lessonTitles" to lessonTitles,
                        "bestGrade" to 0.0,
                        "averageGrade" to 0.0,
                        "attemptsCount" to 0L,
                        "difficultyLevel" to 1L,
                        "reviewIntervalDays" to 1L,
                        "nextReviewEpochMs" to 0L,
                        "firstLessonBonusClaimed" to false,
                        "topicCompletionBonusClaimed" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                createdIds.add(docRef.id)
            }
            Result.success(createdIds)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, basePath)
            Result.failure(e)
        }
    }

    suspend fun deleteTopic(topicId: String): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid/topics/$topicId"
        return try {
            require(topicId.isNotBlank()) { "topicId requerido" }
            db.collection("users").document(uid).collection("topics").document(topicId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- ACADEMIC EVALUATIONS, SPACED REPETITION, ADAPTIVE PROFILE & ECONOMY LEDGER ---

    suspend fun recordAssessmentOutcome(
        profile: StudentProfile,
        pet: VirtualPet?,
        topic: LearningTopic?,
        topicTitleFallback: String,
        lessonIndex: Int,
        evaluationType: EvaluationType,
        approachUsed: String,
        gradeRaw: Double,
        correctCount: Int,
        totalCount: Int,
        aiFeedback: String,
        weakConcepts: List<String>,
        strategyUsed: String = "",
        hintsUsed: Int = 0,
        evolvedNotice: String? = null,
        evolvedPrimaryApproach: String? = null,
        updatedApproachScores: Map<String, Long>? = null,
        updatedStrategyEvidenceScores: Map<String, Long>? = null,
        updatedSubjectStrategyMap: Map<String, String>? = null,
        stagnationAlertTopicId: String? = null
    ): Result<AssessmentOutcome> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val safeGrade = ((gradeRaw.coerceIn(0.0, 5.0)) * 10.0).roundToInt() / 10.0
        val passed = safeGrade >= profile.passingGrade
        val safeTotal = max(1, totalCount)
        val safeCorrect = correctCount.coerceIn(0, safeTotal)
        val topicId = topic?.id?.takeIf { it.isNotBlank() } ?: "general_review"
        val topicTitle = (topic?.title ?: topicTitleFallback).take(115).ifBlank { "Evaluación general" }
        val safeSubject = SubjectCurriculumCatalog.normalizeSubject(topic?.subject ?: "General").take(58)
        val safeStrategy = PedagogicalStrategy.fromKey(strategyUsed.ifBlank { approachUsed }).key

        return try {
            // 1. Write IMMUTABLE academic evaluation record (strictly decoupled from EduCoins)
            val evalRef = db.collection("users").document(uid).collection("evaluations").document()
            evalRef.set(
                mapOf(
                    "userId" to uid,
                    "topicId" to topicId,
                    "topicTitle" to topicTitle,
                    "subject" to safeSubject,
                    "evaluationType" to evaluationType.key,
                    "approachUsed" to LearningApproach.fromKey(approachUsed).key,
                    "strategyUsed" to safeStrategy,
                    "grade" to safeGrade,
                    "passed" to passed,
                    "correctCount" to safeCorrect.toLong(),
                    "totalCount" to safeTotal.toLong(),
                    "hintsUsed" to hintsUsed.coerceIn(0, 50).toLong(),
                    "miniTestReevaluation" to (evaluationType == EvaluationType.MINITEST_ADAPTATIVO),
                    "aiFeedback" to aiFeedback.take(1150),
                    "weakConcepts" to weakConcepts.map { it.take(100) }.take(8),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // 2. Calculate Spaced Repetition & Dynamic Mastery Status for topic
            var newMastery = topic?.statusEnum ?: MasteryStatus.EN_APRENDIZAJE
            var nextReviewDays = 1
            var awardedFirstLessonBonus = false
            var awardedTopicCompletionBonus = false

            if (topic != null && topic.id.isNotBlank()) {
                val prevAttempts = topic.attemptsCount
                val newAttempts = prevAttempts + 1L
                val newAvg = (((topic.averageGrade * prevAttempts) + safeGrade) / newAttempts * 10.0).roundToInt() / 10.0
                val newBest = max(topic.bestGrade, safeGrade)

                val newCompletedLessons = if (evaluationType == EvaluationType.QUIZ_LECCION && passed) {
                    min(topic.totalLessons, max(topic.completedLessons, (lessonIndex + 1).toLong()))
                } else {
                    topic.completedLessons
                }

                // Spaced repetition intervals: 1 -> 3 -> 7 -> 14 -> 30 -> 60 days adapting to real performance
                val scheduleLadder = listOf(1, 3, 7, 14, 30, 60)
                val currentIdx = scheduleLadder.indexOfFirst { it >= topic.reviewIntervalDays.toInt() }
                    .let { if (it == -1) 0 else it }
                nextReviewDays = when {
                    safeGrade >= 4.3 -> scheduleLadder[min(scheduleLadder.lastIndex, currentIdx + 1)]
                    passed -> scheduleLadder[min(scheduleLadder.lastIndex, max(0, currentIdx))]
                    else -> 1 // Needs reinforcement soon
                }
                val nextReviewEpochMs = System.currentTimeMillis() + nextReviewDays * 86_400_000L

                val newDifficulty = when {
                    safeGrade >= 4.5 -> min(5L, topic.difficultyLevel + 1L)
                    safeGrade < profile.passingGrade -> max(1L, topic.difficultyLevel - 1L)
                    else -> topic.difficultyLevel
                }

                // Mastery is NOT automatically "Dominado" just by completing lessons — requires later verification!
                newMastery = when {
                    !passed -> MasteryStatus.NECESITA_REPASO
                    (evaluationType == EvaluationType.EXAMEN_TEMA ||
                        evaluationType == EvaluationType.REPASO_ESPACIADO ||
                        evaluationType == EvaluationType.EXAMEN_SORPRESA) &&
                        newCompletedLessons >= topic.totalLessons &&
                        safeGrade >= 4.0 &&
                        newAttempts >= 2L -> MasteryStatus.DOMINADO
                    newCompletedLessons >= topic.totalLessons && passed -> MasteryStatus.COMPRENDIDO
                    newCompletedLessons > 0L -> MasteryStatus.EN_APRENDIZAJE
                    else -> MasteryStatus.EN_APRENDIZAJE
                }

                if (evaluationType == EvaluationType.QUIZ_LECCION && passed && !topic.firstLessonBonusClaimed) {
                    awardedFirstLessonBonus = true
                }
                if (newCompletedLessons >= topic.totalLessons && passed && !topic.topicCompletionBonusClaimed) {
                    awardedTopicCompletionBonus = true
                }

                db.collection("users").document(uid)
                    .collection("topics").document(topic.id)
                    .update(
                        mapOf(
                            "masteryStatus" to newMastery.key,
                            "completedLessons" to newCompletedLessons,
                            "bestGrade" to newBest,
                            "averageGrade" to newAvg,
                            "attemptsCount" to newAttempts,
                            "difficultyLevel" to newDifficulty,
                            "reviewIntervalDays" to nextReviewDays.toLong(),
                            "nextReviewEpochMs" to nextReviewEpochMs,
                            "firstLessonBonusClaimed" to (topic.firstLessonBonusClaimed || awardedFirstLessonBonus),
                            "topicCompletionBonusClaimed" to (topic.topicCompletionBonusClaimed || awardedTopicCompletionBonus),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
            }

            // Academic progress remains available without authority to credit the wallet.
            val today = todayDateString()
            val yesterday = yesterdayDateString()
            val userRef = db.collection("users").document(uid)

            data class AtomicCreditResult(
                val xpEarned: Long,
                val streakUpdatedTo: Long,
                val badgesAfter: List<String>
            )

            val atomicResult = db.runTransaction { tx ->
                val liveUserSnap = tx.get(userRef)
                val liveXp = liveUserSnap.getLong("xp") ?: profile.xp
                val liveStreak = liveUserSnap.getLong("streakDays") ?: profile.streakDays
                val liveLongest = liveUserSnap.getLong("longestStreak") ?: profile.longestStreak
                val liveProtectors = liveUserSnap.getLong("streakProtectors") ?: profile.streakProtectors
                val liveMultiplier = liveUserSnap.getLong("xpMultiplierRemaining") ?: 0L
                val liveLastActive = liveUserSnap.getString("lastActiveDate") ?: profile.lastActiveDate
                val liveDailyLessons = liveUserSnap.getLong("dailyLessonsCompleted") ?: profile.dailyLessonsCompleted
                @Suppress("UNCHECKED_CAST")
                val liveActiveDates = (liveUserSnap.get("activeDates") as? List<String>) ?: profile.activeDates
                @Suppress("UNCHECKED_CAST")
                val liveBadges = ((liveUserSnap.get("unlockedBadges") as? List<String>) ?: profile.unlockedBadges).toMutableList()
                @Suppress("UNCHECKED_CAST")
                val liveClaimedMilestones = ((liveUserSnap.get("claimedStreakMilestones") as? List<Number>)?.map { it.toLong() }
                    ?: profile.claimedStreakMilestones).toMutableList()
                val liveMissionDate = liveUserSnap.getString("completedMissionsDate") ?: profile.completedMissionsDate
                @Suppress("UNCHECKED_CAST")
                val liveMissionIds = (if (liveMissionDate == today) {
                    (liveUserSnap.get("completedMissionIds") as? List<String>) ?: profile.completedMissionIds
                } else emptyList()).toMutableList()

                // Compute streak & dynamic milestone/mission rewards against LIVE server state
                var newStreak = liveStreak
                var newLongest = liveLongest
                var newProtectors = liveProtectors
                val updatedActiveDates = (liveActiveDates + today).distinct().takeLast(365)
                val newDailyLessons = if (liveLastActive == today) liveDailyLessons + 1L else 1L

                if (liveLastActive != today) {
                    newStreak = when {
                        liveLastActive == yesterday -> liveStreak + 1L
                        liveLastActive.isNotBlank() && liveProtectors > 0L -> {
                            newProtectors -= 1L
                            liveStreak + 1L
                        }
                        else -> 1L
                    }
                    newLongest = max(liveLongest, newStreak)
                }

                if ("primera_leccion" !in liveBadges && passed) liveBadges.add("primera_leccion")
                if (safeGrade >= 4.5 && "nota_sobresaliente" !in liveBadges) liveBadges.add("nota_sobresaliente")
                if (newMastery == MasteryStatus.DOMINADO && "tema_dominado" !in liveBadges) liveBadges.add("tema_dominado")
                if ((evaluationType == EvaluationType.REPASO_ESPACIADO || evaluationType == EvaluationType.EXAMEN_SORPRESA) &&
                    passed && "memoria_fuerte" !in liveBadges
                ) {
                    liveBadges.add("memoria_fuerte")
                }

                if (newStreak >= 7L && 7L !in liveClaimedMilestones) {
                    liveClaimedMilestones.add(7L)
                    if ("racha_7" !in liveBadges) liveBadges.add("racha_7")
                }
                if (newStreak >= 30L && 30L !in liveClaimedMilestones) {
                    liveClaimedMilestones.add(30L)
                    if ("racha_30" !in liveBadges) liveBadges.add("racha_30")
                }
                if (newStreak >= 100L && 100L !in liveClaimedMilestones) {
                    liveClaimedMilestones.add(100L)
                    if ("racha_100" !in liveBadges) liveBadges.add("racha_100")
                }

                if (evaluationType == EvaluationType.QUIZ_LECCION && passed && "mision_leccion" !in liveMissionIds) {
                    liveMissionIds.add("mision_leccion")
                }
                if ((evaluationType == EvaluationType.REPASO_ESPACIADO || evaluationType == EvaluationType.EXAMEN_SORPRESA) &&
                    passed && "mision_tutor_o_repaso" !in liveMissionIds
                ) {
                    liveMissionIds.add("mision_tutor_o_repaso")
                }

                // XP & Level calculation (bounded <= 500 per update to match Firestore rules)
                val baseXp = if (passed) (30L + (safeGrade * 10.0).toLong()) else 15L
                val hasMultiplier = liveMultiplier > 0L
                val xpEarned = min(500L, if (hasMultiplier) baseXp * 2L else baseXp)
                val newXp = liveXp + xpEarned
                val newLevel = (newXp / 200L) + 1L
                val newMultiplierRemaining = if (hasMultiplier) max(0L, liveMultiplier - 1L) else 0L
                val profileUpdate = mutableMapOf<String, Any>(
                    "xp" to newXp,
                    "level" to newLevel,
                    "streakDays" to newStreak,
                    "longestStreak" to newLongest,
                    "streakProtectors" to newProtectors,
                    "xpMultiplierRemaining" to newMultiplierRemaining,
                    "dailyLessonsCompleted" to newDailyLessons,
                    "lastActiveDate" to today,
                    "activeDates" to updatedActiveDates,
                    "unlockedBadges" to liveBadges.distinct().take(50),
                    "completedMissionsDate" to today,
                    "completedMissionIds" to liveMissionIds.distinct().take(20),
                    "claimedStreakMilestones" to liveClaimedMilestones.distinct().take(20),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!evolvedNotice.isNullOrBlank()) {
                    profileUpdate["evolutionNotice"] = evolvedNotice.take(480)
                }
                if (!evolvedPrimaryApproach.isNullOrBlank()) {
                    profileUpdate["primaryApproach"] = LearningApproach.fromKey(evolvedPrimaryApproach).key
                }
                if (!updatedApproachScores.isNullOrEmpty()) {
                    profileUpdate["approachScores"] = updatedApproachScores.entries
                        .take(12)
                        .associate { (k, v) -> LearningApproach.fromKey(k).key to v.coerceIn(0L, 100L) }
                }
                if (!updatedStrategyEvidenceScores.isNullOrEmpty()) {
                    profileUpdate["strategyEvidenceScores"] = updatedStrategyEvidenceScores.entries
                        .take(20)
                        .associate { (k, v) -> k.take(45) to v.coerceIn(0L, 100L) }
                }
                if (!updatedSubjectStrategyMap.isNullOrEmpty()) {
                    profileUpdate["subjectStrategyMap"] = updatedSubjectStrategyMap.entries
                        .take(25)
                        .associate { (k, v) -> k.take(55) to v.take(45) }
                }
                if (stagnationAlertTopicId != null) {
                    profileUpdate["stagnationAlertTopicId"] = stagnationAlertTopicId.take(128)
                }

                tx.update(userRef, profileUpdate)

                AtomicCreditResult(
                    xpEarned = xpEarned,
                    streakUpdatedTo = newStreak,
                    badgesAfter = liveBadges.distinct()
                )
            }.await()

            val xpEarned = atomicResult.xpEarned
            val newStreak = atomicResult.streakUpdatedTo
            val badges = atomicResult.badgesAfter

            // 6. Grow Virtual Pet with student's academic progress (isolated so pet sync error never breaks academic record)
            var evolvedStage: PetStage? = null
            if (pet != null && pet.hatched) {
                runCatching {
                    val petXpGain = if (passed) 35L else 15L
                    val nextPetXp = pet.petXp + petXpGain
                    val computedStage = PetStage.forXp(nextPetXp, hatched = true)
                    val finalStage = if (computedStage.order >= pet.petStage.order) computedStage else pet.petStage
                    if (finalStage.order > pet.petStage.order) {
                        evolvedStage = finalStage
                        if ("amigo_fiel" !in badges) {
                            db.collection("users").document(uid).update(
                                mapOf(
                                    "unlockedBadges" to (badges + "amigo_fiel").distinct().take(50),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    }
                    val newMemory = "Estudiamos \"$topicTitle\" (nota ${String.format(Locale.US, "%.1f", safeGrade)})."
                    val memories = (pet.memories + newMemory).distinct().takeLast(25)
                    val petLine = when {
                        evolvedStage != null -> "¡Woooow! ¡Evolucioné a etapa ${evolvedStage!!.label} estudiando contigo!"
                        safeGrade >= 4.5 -> "¡Increíble nota en $topicTitle! Hoy aprendimos a lo grande."
                        passed -> "¡Genial! Hoy dominamos un paso más en $topicTitle."
                        else -> "¡Buen intento en $topicTitle! Practicar nos hace cada vez más fuertes."
                    }
                    val nextEmotion = if (evolvedStage != null) MochiEmotionalState.ORGULLOSO else if (passed) MochiEmotionalState.CELEBRANDO else MochiEmotionalState.CURIOSO
                    db.collection("users").document(uid)
                        .collection("pets").document("companion")
                        .update(
                            mapOf(
                                "stage" to finalStage.key,
                                "emotionalState" to nextEmotion.key,
                                "education" to min(100L, pet.education + 12L),
                                "happiness" to min(100L, pet.happiness + 8L),
                                "intelligence" to min(1000L, pet.intelligence + if (passed) 6L else 3L),
                                "curiosity" to min(1000L, pet.curiosity + 4L),
                                "petXp" to nextPetXp,
                                "lastVisitEpochMs" to System.currentTimeMillis(),
                                "lastDialogue" to petLine.take(580),
                                "memories" to memories,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                }.onFailure { err ->
                    if (err is CancellationException) throw err
                    (err as? Exception)?.let { handleFirestoreError(it, OperationType.UPDATE, "users/$uid/pets/companion") }
                }
            }

            Result.success(
                AssessmentOutcome(
                    grade = safeGrade,
                    passed = passed,
                    coinsEarned = 0L,
                    xpEarned = xpEarned,
                    rewardDetails = emptyList(),
                    newMasteryStatus = newMastery,
                    nextReviewDays = nextReviewDays,
                    streakUpdatedTo = newStreak,
                    petEvolvedTo = evolvedStage
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/evaluations")
            Result.failure(e)
        }
    }

    // --- VIRTUAL PET CARE, WORLD ROOMS, SHOP & ADVANTAGES ---

    suspend fun performPetCareAction(
        profile: StudentProfile,
        pet: VirtualPet,
        action: String,
        customDialogue: String? = null,
        consumeInventoryItem: InventoryItem? = null
    ): Result<MochiStateTransition> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val petPath = "users/$uid/pets/companion"
        return try {
            val userRef = db.collection("users").document(uid)
            val petRef = userRef.collection("pets").document("companion")
            val expectedCategory = when (action) {
                "feed_item" -> ShopCategory.COMIDA
                "give_gift" -> ShopCategory.REGALO
                "play_toy" -> ShopCategory.JUGUETE
                else -> null
            }
            require((consumeInventoryItem != null) == (expectedCategory != null)) {
                "Selecciona un objeto válido para esta actividad."
            }
            val invRef = consumeInventoryItem?.let {
                require(it.id.isNotBlank() && !it.id.contains('/')) { "Objeto inválido." }
                userRef.collection("inventory").document(it.id)
            }
            val transition = db.runTransaction { tx ->
                val livePet = tx.get(petRef).toObject(VirtualPet::class.java)
                    ?: throw IllegalStateException("No encontramos a tu mascota.")
                require(livePet.hatched) { "Primero debe nacer tu mascota." }
                val liveItem = invRef?.let { ref ->
                    val snapshot = tx.get(ref)
                    require(snapshot.getBoolean("koinVerified") == true) {
                        "El objeto necesita verificación."
                    }
                    val owned = snapshot.toObject(InventoryItem::class.java)
                        ?: throw IllegalStateException("El objeto ya no está disponible.")
                    val catalog = ShopCatalog.byId(owned.catalogId)
                        ?: throw IllegalStateException("El objeto no pertenece al catálogo.")
                    require(owned.userId == uid && owned.quantity > 0L &&
                        owned.catalogId == consumeInventoryItem?.catalogId &&
                        owned.category == catalog.category.key && catalog.category == expectedCategory) {
                        "No tienes un objeto válido para esta actividad."
                    }
                    owned
                }
                val result = MochiPetEngine.applyCareAction(livePet, action, liveItem)
                val nextPet = result.updatedPet
                if (invRef != null && liveItem != null &&
                    ShopCatalog.byId(liveItem.catalogId)?.consumable == true) {
                    tx.update(invRef, mapOf(
                        "quantity" to liveItem.quantity - 1L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ))
                }
                tx.update(petRef,
                    mapOf(
                        "stage" to nextPet.stage,
                        "emotionalState" to result.emotionalState.key,
                        "food" to nextPet.food,
                        "happiness" to nextPet.happiness,
                        "energy" to nextPet.energy,
                        "hygiene" to nextPet.hygiene,
                        "fitness" to nextPet.fitness,
                        "education" to nextPet.education,
                        "rest" to nextPet.rest,
                        "affection" to nextPet.affection,
                        "intelligence" to nextPet.intelligence,
                        "strength" to nextPet.strength,
                        "creativity" to nextPet.creativity,
                        "agility" to nextPet.agility,
                        "curiosity" to nextPet.curiosity,
                        "petXp" to nextPet.petXp,
                        "giftCount" to nextPet.giftCount,
                        "lastVisitEpochMs" to nextPet.lastVisitEpochMs,
                        "lastDialogue" to (customDialogue ?: result.feedbackMessage).take(580),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                result
            }.await()

            // Secondary daily mission reward is isolated so a transient failure never fails pet care
            runCatching {
                completeDailyMissionIfEligible(uid, "mision_mascota")
            }.onFailure { err ->
                if (err is CancellationException) throw err
            }

            Result.success(transition)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, petPath)
            Result.failure(e)
        }
    }

    suspend fun purchaseShopItem(
        profile: StudentProfile,
        pet: VirtualPet?,
        item: ShopItem
    ): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (profile.userId != uid || !EduCoinLedgerGuard.isCanonicalOffer(item)) {
            return Result.failure(IllegalArgumentException("El artículo o su precio no coincide con el catálogo."))
        }

        return try {
            val userRef = db.collection("users").document(uid)
            val invDocId = sanitizeDocId(item.catalogId)
            val invRef = userRef.collection("inventory").document(invDocId)
            val petRef = userRef.collection("pets").document("companion")
            val attemptKey = "${uid}_${item.catalogId}"
            val txId = if (item.consumable) {
                withContext(Dispatchers.IO) {
                    synchronized(purchaseAttempts) {
                        purchaseAttempts.getString(attemptKey, null) ?: run {
                            val id = "koin_buy_${item.catalogId}_${UUID.randomUUID().toString().replace("-", "")}"
                            check(purchaseAttempts.edit().putString(attemptKey, id).commit()) {
                                "No pudimos guardar el identificador de compra."
                            }
                            id
                        }
                    }
                }
            } else "koin_buy_${item.catalogId}"
            val txRef = userRef.collection("transactions").document(txId)

            db.runTransaction { tx ->
                // PHASE A: Read all live server documents first
                val liveUserSnap = tx.get(userRef)
                val liveInvSnap = tx.get(invRef)
                val liveTxSnap = tx.get(txRef)
                val needsPetUpdate = item.catalogId == "ampliacion_vivienda" || item.catalogId == "ventaja_animacion_mascota"
                val livePetSnap = if (needsPetUpdate) tx.get(petRef) else null

                if (liveTxSnap.exists()) {
                    require(liveTxSnap.getBoolean("koinVerified") == true &&
                        liveTxSnap.getString("catalogId") == item.catalogId &&
                        liveTxSnap.getString("txType") == "spend") { "Identificador de compra inválido." }
                    return@runTransaction
                }

                require(liveUserSnap.getLong("koinPolicy") == 1L) { "Tu saldo requiere revisión antes de comprar." }
                require(!liveInvSnap.exists() || liveInvSnap.getBoolean("koinVerified") == true) {
                    "Este artículo requiere revisión en tu inventario."
                }
                val liveCoins = liveUserSnap.getLong("eduCoins") ?: 0L
                val liveOwnedQty = if (liveInvSnap.exists()) (liveInvSnap.getLong("quantity") ?: 0L) else 0L
                val serverError = EduCoinLedgerGuard.validatePurchase(liveCoins, item, liveOwnedQty)
                if (serverError != null) {
                    throw IllegalStateException(serverError)
                }

                val newBalance = liveCoins - item.price
                val liveExtraHints = liveUserSnap.getLong("extraHints") ?: 0L
                val liveMultiplier = liveUserSnap.getLong("xpMultiplierRemaining") ?: 0L
                val liveProtectors = liveUserSnap.getLong("streakProtectors") ?: 0L

                // PHASE B: Atomic ledger write + EduCoins deduction + inventory upsert + pet perk
                tx.set(
                    txRef,
                    mapOf(
                        "userId" to uid,
                        "txType" to "spend",
                        "catalogId" to item.catalogId,
                        "koinVerified" to true,
                        "amount" to item.price,
                        "reason" to "Compra: ${item.name}".take(135),
                        "referenceKey" to txId,
                        "balanceAfter" to newBalance,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )

                val profileUpdates = mutableMapOf<String, Any>(
                    "eduCoins" to newBalance,
                    "lastKoinReceipt" to txId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                when (item.catalogId) {
                    "ventaja_pistas" -> profileUpdates["extraHints"] = min(500L, liveExtraHints + 3L)
                    "ventaja_xp_2x" -> profileUpdates["xpMultiplierRemaining"] = min(100L, liveMultiplier + 3L)
                    "ventaja_protector_racha" -> profileUpdates["streakProtectors"] = min(100L, liveProtectors + 1L)
                }
                tx.update(userRef, profileUpdates)

                if (liveInvSnap.exists()) {
                    tx.update(
                        invRef,
                        mapOf(
                            "quantity" to liveOwnedQty + 1L,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    tx.set(
                        invRef,
                        mapOf(
                            "userId" to uid,
                            "catalogId" to item.catalogId,
                            "name" to item.name.take(78),
                            "category" to item.category.key,
                            "quantity" to 1L,
                            "equipped" to false,
                            "koinVerified" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                if (livePetSnap != null && livePetSnap.exists()) {
                    when (item.catalogId) {
                        "ampliacion_vivienda" -> {
                            tx.update(
                                petRef,
                                mapOf(
                                    "houseExpanded" to true,
                                    "happiness" to 100L,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                        "ventaja_animacion_mascota" -> {
                            @Suppress("UNCHECKED_CAST")
                            val currentAnims = (livePetSnap.get("unlockedAnimations") as? List<String>) ?: (pet?.unlockedAnimations ?: emptyList())
                            val currentHappiness = livePetSnap.getLong("happiness") ?: (pet?.happiness ?: 85L)
                            tx.update(
                                petRef,
                                mapOf(
                                    "unlockedAnimations" to (currentAnims + "baile_estelar").distinct().take(30),
                                    "happiness" to min(100L, currentHappiness + 15L),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    }
                }
            }.await()

            if (item.consumable) {
                withContext(Dispatchers.IO) {
                    synchronized(purchaseAttempts) {
                        if (purchaseAttempts.getString(attemptKey, null) == txId) {
                            purchaseAttempts.edit().remove(attemptKey).commit()
                        }
                    }
                }
            }
            Result.success("¡Compraste ${item.name} por ${item.price} EduCoins!")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/inventory/${item.catalogId}")
            Result.failure(e)
        }
    }

    suspend fun equipInventoryItem(pet: VirtualPet, item: InventoryItem): Result<String> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val petPath = "users/$uid/pets/companion"
        return try {
            val catalog = ShopCatalog.byId(item.catalogId)
                ?: throw IllegalArgumentException("Objeto desconocido.")
            require(!catalog.consumable && catalog.category.key == item.category &&
                item.id.isNotBlank() && !item.id.contains('/')) { "Objeto no equipable." }
            val field = when (catalog.category) {
                ShopCategory.SKIN -> "equippedSkin"
                ShopCategory.ROPA -> "equippedOutfit"
                ShopCategory.ACCESORIO -> "equippedAccessory"
                ShopCategory.DECORACION -> "equippedDecor"
                else -> throw IllegalArgumentException("Este objeto no es equipable.")
            }
            val userRef = db.collection("users").document(uid)
            val petRef = userRef.collection("pets").document("companion")
            val invRef = userRef.collection("inventory").document(item.id)
            val equipped = db.runTransaction { tx ->
                val livePet = tx.get(petRef)
                require(livePet.exists() && livePet.getBoolean("hatched") == true) {
                    "Primero debe nacer tu mascota."
                }
                val snapshot = tx.get(invRef)
                require(snapshot.getBoolean("koinVerified") == true) {
                    "El objeto necesita verificación."
                }
                val owned = snapshot.toObject(InventoryItem::class.java)
                    ?: throw IllegalStateException("No tienes este objeto.")
                require(owned.userId == uid && owned.catalogId == catalog.catalogId &&
                    owned.category == catalog.category.key && owned.quantity > 0L) {
                    "No tienes este objeto."
                }
                val previous = livePet.getString(field).orEmpty()
                val alreadyEquipped = previous == catalog.catalogId
                val previousRef = previous.takeIf {
                    it.isNotBlank() && it != "skin_default" && !alreadyEquipped
                }?.let { userRef.collection("inventory").document(sanitizeDocId(it)) }
                val previousOwned = previousRef?.let { tx.get(it) }
                val nextValue = if (alreadyEquipped) {
                    if (field == "equippedSkin") "skin_default" else ""
                } else catalog.catalogId
                tx.update(petRef, mapOf(
                    field to nextValue,
                    "emotionalState" to MochiEmotionalState.ORGULLOSO.key,
                    "happiness" to min(100L, (livePet.getLong("happiness") ?: 85L) + 5L),
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
                tx.update(invRef, mapOf(
                    "equipped" to !alreadyEquipped,
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
                if (previousRef != null && previousRef != invRef &&
                    previousOwned?.getBoolean("koinVerified") == true &&
                    previousOwned.getString("catalogId") == previous &&
                    previousOwned.getString("category") == catalog.category.key) {
                    tx.update(previousRef, mapOf(
                        "equipped" to false,
                        "updatedAt" to FieldValue.serverTimestamp()
                    ))
                }
                !alreadyEquipped
            }.await()
            Result.success(if (equipped) "¡${catalog.name} equipado!" else "Objeto desequipado")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, petPath)
            Result.failure(e)
        }
    }

    suspend fun consumeExtraHint(profile: StudentProfile): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        if (profile.extraHints <= 0L) {
            return Result.failure(IllegalStateException("No tienes pistas extra disponibles."))
        }
        return try {
            db.collection("users").document(uid).update(
                mapOf(
                    "extraHints" to max(0L, profile.extraHints - 1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
            Result.failure(e)
        }
    }

    private suspend fun completeDailyMissionIfEligible(uid: String, missionId: String) {
        val today = todayDateString()
        val userRef = db.collection("users").document(uid)
        db.runTransaction { tx ->
            val user = tx.get(userRef)
            if (!user.exists()) return@runTransaction
            val completed = if (user.getString("completedMissionsDate") == today) {
                (user.get("completedMissionIds") as? List<*>)?.filterIsInstance<String>().orEmpty()
            } else emptyList()
            if (missionId !in completed) {
                tx.update(userRef, mapOf(
                    "completedMissionsDate" to today,
                    "completedMissionIds" to (completed + missionId).take(20),
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
            }
        }.await()
    }
}

```
