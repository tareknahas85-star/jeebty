# Jeebty (جيبتي) — Native Android Specification

Source: `https://jibti-pocket-envelopes.lovable.app/` (local bundle `C:\Temp\jeebty_web`).
Target: Native Android (Kotlin + Jetpack Compose + Room + OkHttp/HttpURLConnection + Apache POI/ZIP XLSX), RTL (`dir="rtl"`), zero WebView.

## 1. Visual Design System (Exact OKLCH -> Hex)

### Light Theme (Default)
- `background`: `#F8F6F1`
- `foreground`: `#161616`
- `primary` / `hero`: `#034139`
- `primaryForeground` / `heroForeground`: `#F8F6F1`
- `secondary` / `muted`: `#EDEBE0`
- `secondaryForeground`: `#034139`
- `mutedForeground`: `#6F6B6A`
- `accent`: `#D4E6E0`
- `border`: `#E4E0D3`
- `card`: `#FDFCF9`
- `gold`: `#B7A779`
- `goldStrong`: `#968460`
- `teal`: `#438176`
- `burgundy`: `#6C212E`
- `googleBg`: `#FFFFFF`, `googleText`: `#1F1F1F`, `googleBorder`: `#747774`

### Dark Theme (`theme == "dark"`)
- `background`: `#091814`
- `foreground`: `#F3F2EA`
- `primary`: `#92C4B2`
- `primaryForeground`: `#081A16`
- `secondary` / `muted`: `#172824`
- `secondaryForeground`: `#D3E2DC`
- `mutedForeground`: `#929F9A`
- `accent`: `#1D332E`
- `border`: `#273D37`
- `card`: `#121F1C`
- `gold`: `#B7A779`
- `goldStrong`: `#C4B385`
- `teal`: `#74B3A7`
- `burgundy`: `#E98791`
- `hero`: `#00352C`
- `heroForeground`: `#F8F6F1`
- `googleBg`: `#131415`, `googleText`: `#E3E3E1`, `googleBorder`: `#909390`

### Typography (`app/src/main/res/font/`)
- Display (`Beiruti`): `beiruti_medium`, `beiruti_bold`, `beiruti_extrabold`
  - `h1`: 31sp ExtraBold (`800`), lineHeight 1.15
  - `h2`: 23sp Bold (`750`)
  - `h3`: 21sp Bold (`700`)
  - `brand`: 25sp ExtraBold (`800`)
  - `hero-number`: 58sp ExtraBold (`800`), LTR; `.hero-small`: 45sp
  - `hero-divider strong`: 22sp Bold
  - `daily strong`: 30sp Bold (`gold-strong`)
  - `list-item .value`: 26sp Bold (`primary`), LTR
  - `debt-summary strong`: 40sp Bold, LTR
  - `avatar`: 24sp Bold (`42dp` circle, `accent` bg, `primary` text)
  - `report-legend strong`: 20sp Bold
- Body (`IBM Plex Sans Arabic`): `ibm_plex_sans_arabic_regular`, `ibm_plex_sans_arabic_medium`, `ibm_plex_sans_arabic_semibold`
  - `body`: 14sp Regular
  - `subtitle`: 12sp, `mutedForeground`
  - `field label`: 12sp, `mutedForeground`; `input/select`: 47dp height, 12dp radius, `secondary` bg, `border` stroke, 15sp

### Layout & Chrome
- App Header: `padding 24dp top, 20dp horizontal, 18dp bottom`; Start: Screen title (`h1`, `primary`) + subtitle (`12sp`, `mutedForeground`, default current month `ar-SY` e.g. `كانون الأول ٢٠٢٦` or device locale month/year); End: Brand link (`/`), 45dp `jibti-logo` vector + `"جيبتي"` (`25sp`, `Beiruti ExtraBold`, `primary`).
- Offline Banner (when `!online`): `"بدون نت · عملياتك بتنحفظ على الجهاز"` with CloudOff icon in `teal`.
- Bottom Dock (fixed bottom, `background` bg, 1dp `border` top):
  - Composer row (hidden on `report`, `settings`, `scan`, `shared`):
    - Primary pill button (`51dp` height, `primary` bg, `primaryForeground` text, `Beiruti Bold` 17sp): `+ مصروف` (or `+ دخل جديد` on `/income`, `+ دين جديد` on `/debts`)
    - Camera circle button (`51dp`, `secondary` bg, `1dp` `gold` border, `primary` icon) -> navigates to `/scan`
    - Mic circle button (`51dp`, `secondary` bg, `1dp` `gold` border, `primary` icon; turns `burgundy` pulsing with Stop square when recording) -> records audio & queues `"voice"` job
  - Tab Bar (5 tabs, `47dp` height, `12dp` radius, active tab has `secondary` bg + `primary` icon/text):
    1. `/` — `الرئيسية` (Home)
    2. `/income` — `الدخل` (Wallet)
    3. `/report` — `التقرير` (Chart)
    4. `/debts` — `الديون` (BookOpen)
    5. `/settings` — `إعدادات` (Settings)

## 2. Data Model & Business Logic
- **Currency & Number Formatting**:
  - `en-US` digits with up to 2 fraction digits (`#,##0.##`)
  - USD: `"${num}$"` ; SYP: `"${num} ل.س"`
  - `toUsd(amount, currency, fx) = if (currency == "USD") amount else amount / fx`
  - Current month key: `YYYY-MM`
- **Default Envelopes** (`id, name, kind, budget=0`):
  1. `rent` — `إيجار` (`fixed`)
  2. `food` — `أكل` (`variable`)
  3. `transport` — `مواصلات` (`variable`)
  4. `outings` — `طلعات` (`variable`)
  5. `saving` — `توفير` (`saving`)
  6. `emergency` — `طوارئ` (`emergency`)
- **Calculations (for month `YYYY-MM`)**:
  - `monthSummary`: sum of `toUsd` for non-deleted `income` and `expense` in month.
  - `remainingMonth = income - expense`
  - `daysLeftInMonth = lastDayOfMonth - todayDayOfMonth + 1`
  - `dailyBudget = max(0.0, remainingMonth / daysLeftInMonth)`
  - `envelopeBalance(env, month)`: starts at `env.budget`, `+ allocation (to env)`, `+ transfer (to env)`, `- transfer (from env)`, `- expense (from env)` in `month`.
  - `envelopeSpent(env, month)`: sum of `expense` in `env` in `month`.
  - `envelopeTotal(env, month) = balance + spent`.
  - `unallocatedIncome(month)`: sum of `income` minus sum of `allocation` in `month`.
- **Recurring Rules Auto-Application**:
  - On app launch / when `fx` is available: for each enabled rule, clamp `day` to month's max days -> `dueDate = YYYY-MM-DD`. If `dueDate <= today` and `dueDate >= rule.createdAt.slice(0,10)`, create transaction with deterministic id `recurring:${rule.id}:${YYYY-MM}` if not already present.
- **Live FX API (`sypnow.com`)**:
  - Market: `GET https://sypnow.com/api/v1/rates/latest?type=market&pair=USD_SYP&city=damascus` (`data` item with `sourceType=="market" && city=="damascus"` -> `mid`, `timestamp`, `freshness`)
  - Official: `GET https://sypnow.com/api/v1/rates/latest?type=official&pair=USD_SYP` (`data` item with `sourceType=="official"` -> `mid`)
  - 1m Series (Report): `GET https://sypnow.com/api/v1/rates/series?pair=USD_SYP&type=market&range=1m&city=damascus` (`data.stats.changePct`)
  - Rate alert check: if previous `fx.market` exists and `abs((newMid - oldMid) / oldMid * 100) >= alertThreshold` and `rateAlerts == true`, show toast/notification `"سعر الدولار طلع/نزل X.X%"`.
- **Excel Export & Import (`.xlsx`)**:
  - Export workbook `جيبتي-YYYY-MM-DD.xlsx` with 4 sheets: `العمليات`, `الظروف`, `الديون`, `المصاريف الثابتة`, preserving exact schema fields so exported files can be re-imported seamlessly.
  - Import `.xlsx` parses the 4 sheets and merges by `id` + latest `updatedAt`.
- **Cloud Auth / AI Receipt-Voice Analysis / Shared Envelope**:
  - Web uses Lovable OAuth broker (`https://oauth.lovable.app`) + Supabase (`https://c--ab609e53-5578-4a75-bcde-551445ae38a6-prod.lovable.cloud`) + TanStack Start server function hash for AI media parsing.
  - Native Android: support local guest ledger completely offline/online via Room; for receipt scan (`/scan`) & voice recording, capture real image/audio into `jobs` queue, run local receipt OCR/text parser or manual review dialog (`راجع وأضف المصروف`) + retry/delete; for Google Sign-In / Shared Envelope, implement full UI & local shared envelope mode + note any Lovable-server-only OAuth/AI endpoints clearly if blocked without browser OAuth callback.
