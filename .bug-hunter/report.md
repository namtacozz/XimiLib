# Bug Hunter Report

- Findings reviewed: 6
- Confirmed: 5
- Dismissed: 0
- Manual review: 1
- Unreviewed: 0

## Confirmed Bugs
- BUG-1 | Medium | sources\src\main\java\com\ximilib\application\service\impl\CirculationServiceImpl.java | renewLoan() guards against null ticket.getDueDate() on line 305 but unconditionally dereferences ticket.getDueDate().plusDays(...) on line 317, causing a NullPointerException if Hantranhan is NULL in the database.
  Confidence: 93 (high) | INDEPENDENTLY_VERIFIED
  Analysis: Medium: crash on a reachable subset of valid inputs. CirculationServiceImpl.java:305 guards `ticket.getDueDate() != null`, but line 317 unconditionally calls `ticket.getDueDate().plusDays(...)`. db/migrations/V2__srs_schema_updates.sql:26 makes Hantranhan nullable and db/seed/seed_demo_loans.sql inserts loans with NULL Hantranhan.
- BUG-2 | Medium | sources\src\main\java\com\ximilib\infrastructure\gateway\SePayPaymentGateway.java | verifyPayment() and matchesPaymentCodeAndAmount() do not reject null/blank paymentCode or non-positive expectedAmount, and match paymentCode anywhere in a '{'-split JSON fragment instead of the transaction_content field.
  Confidence: 86 (high) | INDEPENDENTLY_VERIFIED
  Analysis: Medium: weak payment verification boundary. Reachability: AUTHENTICATED. Exploitability: MEDIUM. SePayPaymentGateway.java:39-75 does not reject null/blank paymentCode or non-positive expectedAmount and splits JSON by '{' without scoping the match to transaction_content, allowing false-positive verification if paymentCode appears in another field or is blank.
- BUG-3 | Medium | sources\src\main\java\com\ximilib\application\service\impl\CirculationServiceImpl.java | reportLoss() skips creating or updating the fine record when an unpaid fine already exists for the borrow detail, leaving the database fine at the stale amount while returning the newly calculated CompensationResultDto.
  Confidence: 89 (high) | INDEPENDENTLY_VERIFIED
  Analysis: Medium: wrong persisted state for a reachable edge case. CirculationServiceImpl.java:195-218 skips updating the existing unpaid fine in the `else` branch when findUnpaidFineByDetailId() returns a fineId, while returning the newly computed CompensationResultDto.
- BUG-4 | Medium | sources\src\main\java\com\ximilib\application\service\impl\CirculationServiceImpl.java | reserveBook() performs no validation on userId/bookId or patron eligibility (card active/expired, overdue loans, unpaid fines, duplicate reservation) and generates a 6-digit timestamp-modulo ID prone to primary-key collisions.
  Confidence: 88 (high) | INDEPENDENTLY_VERIFIED
  Analysis: Medium: missing business-rule enforcement and collision-prone ID generation. CirculationServiceImpl.java:328-333 and its UI callers (BookDetailModalPanel.java:312-335, ReaderBorrowRegistrationView.java:580-605) perform no card, overdue, fine, or duplicate-reservation checks and use `DC-` + 6-digit timestamp modulo.
- BUG-5 | Medium | sources\src\main\java\com\ximilib\presentation\component\LoginFormPanel.java | LoginFormPanel pre-fills hardcoded staff credentials ('kien.phan' / '123456') whenever no remembered username is stored in Preferences.
  Confidence: 95 (high) | INDEPENDENTLY_VERIFIED
  Analysis: Medium: hardcoded staff credentials exposed in UI. Reachability: EXTERNAL. Exploitability: EASY. LoginFormPanel.java:427-434 pre-fills 'kien.phan' / '123456' whenever no remembered_username preference exists.

## Manual Review
- BUG-6 | sources\src\main\java\com\ximilib\infrastructure\security\SecurityUtil.java | encryptAes() and decryptAes() use AES/ECB/PKCS5Padding without an initialization vector, producing deterministic ciphertext for identical CCCD values.
  Confidence: 72 (medium)
  Analysis: SecurityUtil.java:67,84 uses AES/ECB/PKCS5Padding (CWE-327), which leaks CCCD equality via deterministic ciphertext. However, UserRepositoryImpl.java:118-130 (existsByCccd) relies on deterministic encryptAes() for SQL equality lookup. Requires architectural decision to add a keyed HMAC-SHA256 blind-index column and migrate existing Cccd rows before switching to AES/GCM/NoPadding.

## Dismissed Findings
- None

## Unreviewed Findings
- None
