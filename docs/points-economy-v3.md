# Points v3 — proposed economy calibration
Supersedes v2 reward eligibility: verified completed lessons, passed assessments, rubric-validated presentations, daily streaks. Currency Points, ₱, integer hundredths. Base arrays by difficulty: lesson [2,4,6,10,15], exam [5,10,15,25,40], presentation [8,15,23,38,60]. Grade bands for exams/presentations remain 0/60/80/100/120%; exam difficulty multipliers 100/125/150%. Repeats for equivalent evidence per activity family 100/20/10/5/0%; canonical objective identity, not titles; no splitting lessons to farm. Lesson evidence required; no grade penalty for speed. Authorized spaced review 10% base once per 7-day window, max 4 per 30 days, not stackable. Ordinary daily cap ₱120 including daily streak ₱2; milestone credits exempt, lifetime once: 3:5,7:15,14:30,30:75,60:150,100:300,180:600,365:1500. No learning restrictions upon cap.
Scenario balances for 2 intermediate classes +1 intermediate assessment daily at 100%: daily 20; days 7:160,30:725,90:2075,365:9975 (gross, no spending). Catalog calibration: entry 10–40, common 60–150, rare 250–650, epic 900–1800, legendary 2500–4000; evaluate annual collection cost and actual completion distribution before launch. Wishlist shows remaining balance, estimated activities, optional notification, no pressure or paid prompts after failure. All items earnable, milestone exclusives not purchasable; no cash-out or random loot.
Future Adult/guardian-authorized billing only, disabled now. Illustrative COP packs: 100=2900, 220=5900, 500=11900, 1100=24900. Contribution scenario gross /1.19 * .85 (assuming VAT-inclusive 19% applicable and 15% platform fee on pre-tax base), before fee VAT, AI, cloud, refunds and taxes. Verify accounting and platform eligibility before launch. No claim of profit, no purchase implementation. References: https://www.duolingo.com/help/what-is-a-streak ; https://habitica.com/static/faq ; https://support.google.com/googleplay/android-developer/answer/112622 ; https://support.google.com/googleplay/android-developer/answer/138000 . Backend change pending technical owner and tests; PointsRewardPreview v3 is display-only; authoritative integration pending. Prices and behavior hypotheses, not empirical results.
## Revision: mastery-sensitive assessment repetition (supersedes fixed repeat schedule for exams and presentations)
Track approved attempts and best validated grade by UID and canonical competency/equivalence group, not global attempt count or generated title. Proposed bands: basic 3.00–3.99, high 4.00–4.49, superior 4.50–5.00. First approved attempt 100%; second approved attempt: previous best below 4.00 and new grade >=4.50: 50%; previous best >=4.00: 15%; otherwise improvement: 30%; otherwise 20%. Third 10%, fourth 5%, fifth onward 0%. Failed attempts award zero and do not consume approved attempt allowance. New non-equivalent competency starts at 100%; changing title or questions alone does not reset. Use best grade and count from authoritative history, atomic idempotent credit. Grade multiplier and difficulty multiplier still apply before repeat factor, floor once in integer hundredths. Authorized spaced reviews remain separate, nonstacking. Lesson repeat schedule unchanged. Examples advanced base 15: 3.2 then 5.0 => 9 and 9; 5.0 then 5.0 => 18 and 2.70; third 5.0 => 1.80. These thresholds are proposed calibration, not deployed runtime. Backend and tests pending.

## Closing acceptance and catalog simulation
{
  "paidPermanentItems": 220,
  "totalPricePoints": 157790,
  "days": [
    7,
    30,
    90,
    365
  ],
  "scenarios": [
    {
      "name": "ocasional",
      "daily": 7,
      "balances": [
        69,
        335,
        905,
        5230
      ]
    },
    {
      "name": "regular",
      "daily": 20,
      "balances": [
        160,
        725,
        2075,
        9975
      ]
    },
    {
      "name": "intensivo",
      "daily": 44,
      "balances": [
        328,
        1445,
        4235,
        18735
      ]
    }
  ]
}
Gross theoretical balances, no spending, all days active, no repeated content. Not measured retention. Wallet must expose immutable ledger, reason, timestamp, balance, source ID and reward breakdown. Wishlist uses current balance and conservative estimates, never promises credit. Trusted backend transaction must atomically validate UID, evidence, canonical competency, history, daily cap and unique event ID; deny direct client wallet writes. Offline events pending until verified; retries return original receipt. Migrate legacy balances and historical units with version marker and reconciliation, preserve value. No payment SDK or real-money checkout. Acceptance: concurrent duplicate events, cross-user writes, forged difficulty/grade, boundary grades, repeat improvement, new topic, daily timezone, cap, milestone uniqueness, migration retry, purchase ownership, insufficient funds and refunds. Technical owner implements backend and security tests; UI preview not authority.

## Pricing revision 3
189 individually adjusted prices, 220 paid permanent items total ₱56,290 versus ₱157,790. Prior simulation total is historical. Vehicle prices retained. Catalog remains nonproduction until assets and authoritative purchase integration are verified.
