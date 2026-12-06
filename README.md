# InventoryManager

**[Open the completed application on the module5-database branch](https://github.com/jestercruz/InventoryManager-CS499/tree/module5-database)** · [Download the final source ZIP](https://jestercruz.github.io/files/CS499-Final.zip)

GitHub opens this repository on `main`, which preserves the starting point for my CS 499 capstone. The final branch includes all three enhancements described below.

I developed InventoryManager in Java for CS 360 at Southern New Hampshire University. The Android app stores inventory in SQLite and supports local accounts, item searches, quantity adjustments, and optional out-of-stock SMS alerts. For my capstone, I extended it to help users prioritize shortages and investigate changes in stock.

[Jester Cruz’s ePortfolio](https://jestercruz.github.io/) · [Code review](https://youtu.be/XuXaRn5sp_Y) · [Enhancement narratives](https://jestercruz.github.io/#enhancements)

## Follow the changes

Each branch builds on the previous stage.

| Branch | What to look for |
| --- | --- |
| [main](https://github.com/jestercruz/InventoryManager-CS499/tree/main) | The starting inventory workflow. The [original CS 360 submission](https://jestercruz.github.io/files/CS360-Original.zip) is also available. |
| [module3-software-design](https://github.com/jestercruz/InventoryManager-CS499/tree/module3-software-design) | A ViewModel, service, and repository interface separate stock adjustments from the Android screen. |
| [module4-algorithms](https://github.com/jestercruz/InventoryManager-CS499/tree/module4-algorithms) | A bounded priority queue ranks shortages and resolves ties at the ten-item cutoff. |
| [module5-database](https://github.com/jestercruz/InventoryManager-CS499/tree/module5-database) | SQLite saves a quantity change and its history entry in one transaction. A version 2 to 3 migration preserves existing accounts and inventory. |

## Run the final version

1. Download and extract the final ZIP above, or clone the final branch using the commands below.
2. Open the directory containing `settings.gradle` in Android Studio. Let Gradle sync and install the requested SDK components.
3. Use an emulator or device running Android 14 (API 34) or later. The project compiles against SDK 36.1, specifies JDK 21 for the Gradle daemon, and targets Java 11 language compatibility.
4. Run the `app` configuration. Create a test account, then log in. Leave SMS disabled for the walkthrough.

```powershell
# Clone the branch containing the complete capstone project.
git clone --branch module5-database https://github.com/jestercruz/InventoryManager-CS499.git

# Enter the project root before running Gradle commands.
cd InventoryManager-CS499
```

## Try a stock adjustment

On a fresh installation, add a capacitor with item number `CAP-001`, location `Shelf A`, quantity **3**, and low-stock threshold **5**.

1. Open **Restock Recommendations**. The capacitor should show a shortage of **2**.
2. Return to inventory and increase its quantity once. The recommendation should now show a shortage of **1**.
3. Open **Stock Movement History**. The newest entry should show a change of **+1**, from **3** to **4**.
4. Increase the quantity to **5**. The item should disappear from the recommendations, and its adjustments should remain in history.

## Design decisions

- **Ranking.** [RestockRanker.java](https://github.com/jestercruz/InventoryManager-CS499/blob/module5-database/app/src/main/java/com/jestercruz/inventorymanager/RestockRanker.java) ranks positive shortages by size, then favors lower item IDs on ties. With a fixed limit of ten, ranking takes linear time and constant extra space. The repository still loads the full input list. The ranking does not account for part criticality or supplier lead time.
- **Consistency.** [DatabaseHelper.java](https://github.com/jestercruz/InventoryManager-CS499/blob/module5-database/app/src/main/java/com/jestercruz/inventorymanager/DatabaseHelper.java) checks the current quantity inside the transaction and rejects invalid results, including integer overflow. A failed history write rolls back the adjustment. The dialog shows the 20 most recent changes across all items.
- **Privacy and recovery.** The app retains salted password hashing and uses parameterized queries. Android backup rules exclude the inventory database and saved session from supported backup and transfer paths. A production deployment would need a secure recovery plan.


Use PowerShell in the final project root. For instrumentation tests, start a dedicated emulator with disposable data.

```powershell
# Run local JUnit tests without an emulator.
.\gradlew.bat testDebugUnitTest

# Run the Android tests on the connected test emulator.
.\gradlew.bat connectedDebugAndroidTest
```

| Suite | Project-specific tests | Coverage |
| --- | ---: | --- |
| InventoryServiceTest | 8 | Adjustment results and ranked recommendations through a fake repository |
| RestockRankerTest | 6 | Ordering, filtering, empty input, the result limit, and ties |
| DatabaseHelperTest | 4 | Successful writes, negative quantity rejection, rollback, and migration on Android |

At the final database milestone, 15 local tests and five Android instrumentation tests passed. Each total includes one Android Studio sample test. The Android database tests exercise the real SQLite operations that the fake repository cannot verify.

## Project notes

This is an academic project by Jester Cruz. The [portfolio narratives](https://jestercruz.github.io/#enhancements) describe the development process, testing, and use of OpenAI ChatGPT. I also used ChatGPT to help draft this README.
