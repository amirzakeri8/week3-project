# ExpenseSplit (تقسیم هزینه) — Agent Guide

## 1. Project Overview
ExpenseSplit is a Kotlin Android app built with Jetpack Compose and Material 3 (RTL Persian UI). The supplied Home screen creates and opens groups. Our goal is to complete `GroupScreen.kt` (member management, Add Expense form with validation, and Receipt/settlement display) strictly matching the Figma frames, and polish the create-group dialog visibility in dark theme inside `HomeScreen.kt`.

## 2. Build, Test & Run Commands
Run all commands from the repository root (`week3-project/`):

~~~sh
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew installDebug
~~~

- Launch app via ADB:

~~~sh
adb shell am start -n com.mse.expensesplit/.MainActivity
~~~

- Verify `./gradlew assembleDebug` and `./gradlew testDebugUnitTest` (all 7 tests must pass) after code changes.

## 3. Key File Paths & Editable Scope
- **Primary entry point to implement:** `app/src/main/java/com/mse/expensesplit/ui/screens/GroupScreen.kt`
- **Home screen (only for fixing dark-theme create-group dialog visibility while preserving existing flow):** `app/src/main/java/com/mse/expensesplit/ui/screens/HomeScreen.kt`
- **Navigation (preserve existing routes & selected group ID flow):** `app/src/main/java/com/mse/expensesplit/MainActivity.kt`
- **In-memory data store (use for members & expenses):** `app/src/main/java/com/mse/expensesplit/data/GroupStore.kt`
- **Figma-to-code component & token reference:** `docs/DesignMapping.md`

## 4. Strictly Locked Files (DO NOT MODIFY)
Never edit, rename, or bypass these files:
- `app/src/main/java/com/mse/expensesplit/data/SettlementCalculator.kt`
- `app/src/main/java/com/mse/expensesplit/ui/components/Buttons.kt`
- `app/src/main/java/com/mse/expensesplit/ui/components/Inputs.kt`
- All files under `app/src/main/java/com/mse/expensesplit/ui/theme/` (`Color.kt`, `Type.kt`, `Dimens.kt`, `Theme.kt`)
- Gradle build scripts (`build.gradle.kts`, `app/build.gradle.kts`, `settings.gradle.kts`) — do not add new dependencies.

## 5. Figma Design Sources (Read via Figma MCP)
Inspect these frames with Figma MCP and match layout, spacing, typography, hierarchy, and colors without arbitrary stylistic changes:
- **Add Expense:** [https://www.figma.com/design/8lRbBOaZOkL0ZxnySo6tqR/Expense-Splitter--Community-?node-id=26-2&t=w4KI50JYfl7in4CJ-4](https://www.figma.com/design/8lRbBOaZOkL0ZxnySo6tqR/Expense-Splitter--Community-?node-id=26-2&t=w4KI50JYfl7in4CJ-4)
- **Add Expense - Errors:** [https://www.figma.com/design/8lRbBOaZOkL0ZxnySo6tqR/Expense-Splitter--Community-?node-id=26-99&t=w4KI50JYfl7in4CJ-4](https://www.figma.com/design/8lRbBOaZOkL0ZxnySo6tqR/Expense-Splitter--Community-?node-id=26-99&t=w4KI50JYfl7in4CJ-4)
- **Receipt:** [https://www.figma.com/design/8lRbBOaZOkL0ZxnySo6tqR/Expense-Splitter--Community-?node-id=26-71&t=w4KI50JYfl7in4CJ-4](https://www.figma.com/design/8lRbBOaZOkL0ZxnySo6tqR/Expense-Splitter--Community-?node-id=26-71&t=w4KI50JYfl7in4CJ-4)
- **Home - New Group Dialog:** [https://www.figma.com/design/8lRbBOaZOkL0ZxnySo6tqR/Expense-Splitter--Community-?node-id=26-53&t=w4KI50JYfl7in4CJ-4](https://www.figma.com/design/8lRbBOaZOkL0ZxnySo6tqR/Expense-Splitter--Community-?node-id=26-53&t=w4KI50JYfl7in4CJ-4)

### Design & Architecture Rules
- Reuse the supplied components (`PrimaryButton`, `SecondaryButton`, `TextInput`, `NumberInput`, `SelectInput`, `TextSelectInput`) mapped in `docs/DesignMapping.md`.
- Use only theme tokens (`MaterialTheme.colorScheme`, `MaterialTheme.typography`, and `Dimens.kt` tokens). Avoid hardcoded colors, font sizes, and spacing values.
- Always compute settlements using `SettlementCalculator.calculateTransfers`; never reimplement settlement math in the UI.
- Always read and inspect files/frames and propose a concise plan before editing code.

## 6. Success Criteria & End-to-End Verification
1. **Members:** Newly created groups start empty. Users can add members to the currently opened group. Submitting an empty/blank member name displays an inline error beside the field and does not add a member.
2. **Add Expense Form & Validation:**
   - Captures title, amount (whole tomans, positive, within `Long` range), payer (from current group), and participants (at least one member from current group).
   - Invalid inputs display inline errors beside each invalid field; invalid expenses are never saved.
   - Valid expenses save to the active group in `GroupStore` and immediately refresh the UI.
3. **Receipt View:**
   - Displays all saved expenses for the group, the total amount, and transfers from `SettlementCalculator.calculateTransfers` with member IDs resolved to member names.
   - Explicitly handles both the **empty expenses state** and the **no debts / settled state**.
4. **End-to-End Demo Scenario (for ADB `demo.mp4` recording):**
   - Create a group and add **سارا**, **علی**, and **نیما**.
   - Submit an incomplete expense form -> inline validation errors appear and the receipt remains empty.
   - Save a **تاکسی** expense of **90,000** tomans paid by **سارا** and shared by all three (**سارا**, **علی**, **نیما**).
   - Verify the receipt shows the taxi expense, total **90,000** tomans, and transfers: **علی** pays **سارا** **30,000** tomans and **نیما** pays **سارا** **30,000** tomans.
