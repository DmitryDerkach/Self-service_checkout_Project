# Self-service checkout (Java, 2021)

[![Build, run and test](https://github.com/DmitryDerkach/Self-service_checkout_Project/actions/workflows/ci.yml/badge.svg)](https://github.com/DmitryDerkach/Self-service_checkout_Project/actions/workflows/ci.yml)
[![The page](https://img.shields.io/badge/GitHub%20Pages-recorded%20sessions-E2574C)](https://dmitryderkach.github.io/Self-service_checkout_Project/)
[![Open in GitHub Codespaces](https://github.com/codespaces/badge.svg)](https://codespaces.new/DmitryDerkach/Self-service_checkout_Project?quickstart=1)

[![The page with recorded sessions](docs/images/page-hero.png)](https://dmitryderkach.github.io/Self-service_checkout_Project/)

A project that emulates the operation of a self-service checkout, written in Java as a **test assignment from
Cleverteck** in November 2021. It is a **console program in plain Java** (no libraries): a menu, a catalogue of nine
products, a discount on stock items, bonus cards, a receipt that can be saved to a file, and a purchase given on the
command line. The text of the assignment is not kept, so everything below is described from the code.

It was written as an Eclipse project in three days (9 commits on 2021-11-19 ... 2021-11-21, with a jar exported from
Eclipse in the later ones). In February 2023 the same files were committed again in one go (3 commits on 2023-02-01),
and the repository started from that day; in 2026 the first history was added back (see [History](#history)).
Also in 2026 the bugs found by running it were fixed, and it got a Maven build, tests, a one-command start and a page
with recorded sessions.

## Three ways to see it work

| | How | What you get |
|---|---|---|
| 🌐 **In the browser, nothing to install** | [**the page**](https://dmitryderkach.github.io/Self-service_checkout_Project/) | Sessions of the real program recorded by GitHub Actions: the questions, the answers and the receipt. Plus nine bugs of 2021 replayed on the code of 2021 and of 2026 with the same input |
| ☁️ **In GitHub Codespaces** | [**Open in Codespaces**](https://codespaces.new/DmitryDerkach/Self-service_checkout_Project?quickstart=1) | A cloud machine with JDK 17. The jar is built when the codespace is created. Type `./run.sh` in its terminal and you are at the checkout |
| 💻 **On your machine** | `./run.sh` (Git Bash / Linux / macOS) or `.\run.ps1` (PowerShell) | The same with JDK 11+. See [How to run](#how-to-run) |

## What the checkout does

```text
Hello! Welcome to the self-service checkout. Please select one of the available numbers below:
1. Print list of all products
2. Generate purchase receipt
3. Generate purchase receipt from user-predefined input
4. Exit
```

| Menu item | What happens |
|---|---|
| **1** | The list of products with their id and price. Stock items are marked `Stock item!` |
| **2** | You type the purchase as `id-quantity_id-quantity`, e.g. `1-2_3-6` = 2 × PORK and 6 × SHRIMP. Then: a bonus card (Y/N), the receipt, save it to `Receipt.txt` (Y/N) |
| **3** | The same, but the purchase comes from the first program argument and the card from the second one: `./run.sh args 1-2_3-6 333` |
| **4** | "Come shopping again!" |

**How the total is computed** (whole dollars, every division drops the cents):

1. Line total = price × quantity. A **stock item** bought **more than 5 times** gets **10% off** that line.
2. The line totals are added up: the "Intermediate amount".
3. A bonus card takes a percentage of the whole receipt: **111 → 10%, 222 → 20%, 333 → 30%**.

The receipt of `1-2_3-6` with card 222, as the program prints it:

```text
-------------------------------
      CASH RECEIPT
    Supermarket 123
12, Milkyway galaxy/ Earth
Tel: 123-456-7890
Cashier: #1520  Date:2026-12-05
		Time:15:37
-------------------------------
QTY  DESCRIPTION  PRICE  TOTAL
 2     PORK        25     50
 6   SHRIMP        10     54
-------------------------------
Intermediate amount:      $104
Discount:            	  20%
TOTAL:            	  $84
```

SHRIMP is a stock item: 6 × 10$ = 60$ − 10% = 54$. Then 104$ − 20% = 104 − 20 = 84$ (20.8 is cut to 20).

## Under the hood

Five classes, one package each:

```mermaid
flowchart LR
    U(["customer<br/>(keyboard or args)"]) --> AR["runner.ApplicationRunner<br/>menu, questions,<br/>receipt text, Receipt.txt"]
    AR -->|"is the input<br/>id-quantity_...?"| V["validator.Validator<br/>regular expressions<br/>+ quantity 1-999 (2026)"]
    AR -->|"one call per<br/>id-quantity"| R["receipt.Receipt<br/>quantity, price,<br/>line total, -10%"]
    R --> P["database.Products<br/>9 products: price,<br/>stock item?"]
    AR -->|"discount of<br/>the card"| B["bonuscards.BonusCards<br/>111 / 222 / 333"]
    classDef main fill:#FFF8E7,stroke:#E2574C,color:#1E2A3A,stroke-width:2px
    classDef default fill:#E9EDF2,stroke:#1E2A3A,color:#1E2A3A
    class AR main
```

- `Products` and `BonusCards` are **enums**: the "database" is the list of constants. The id of a product is its
  `ordinal()`, its position in the enum.
- `Receipt` keeps four arrays with one cell per product of the catalogue (the index is the id). Typing the same id
  twice adds the quantities: `1-2_1-3` is 5 × PORK.
- `Validator` uses two regular expressions: `(?:[0-8]-[0-9]+_)+[0-8]-[0-9]+` for several parts and `[0-8]-[0-9]+` for
  one. The program takes the id as the **first character** of a part, which is why an id is one digit.
- `ApplicationRunner` has one `Scanner(System.in)` for the whole session, in a static field. Every question is a
  small loop that asks again after a wrong answer (since 2026, the bonus card and the save questions too).

On the page every session shows the questions, the answers (in yellow) and the receipt on "paper":

![A session on the page](docs/images/page-sessions.png)

## The bugs of 2021

All of them were found by running the program, and all of them are covered by a test now. On the page each one is
replayed with the same input on the code of 2021 (compiled from commit `c87cb4b`, whose files are identical to the last
commit of November 2021) and on the code of 2026:

![A bug of 2021 replayed next to the fixed code](docs/images/page-bugs.png)

| # | Input | 2021 | 2026 |
|---|---|---|---|
| 1 | `2`, `0-6` (6 × MILK) | 11$: 10% off, although MILK is not a stock item. The mark `Stock item!` did not change anything | 12$: the discount is only for stock items |
| 2 | bonus card question answered `X` | "try again", but no new question; the receipt ended with the word **`null`** | the question is repeated |
| 3 | save question answered `X` | "try again", then back to the menu: the receipt was neither saved nor asked about again | the question is repeated |
| 4 | `1-0` | accepted: a receipt without lines, total 0$ | "Wrong input!" |
| 5 | `8-999999999` | int overflow: **TOTAL: $-1430941140** | "Wrong input!" (a quantity is 1–999) |
| 6 | `1-99999999999` | `NumberFormatException`, the program crashed | "Wrong input!" |
| 7 | menu 3 with the argument `abc`, then menu 2 | the program called its own `main(null)`: a second copy of the program started inside the first one, and every later use of the arguments threw a `NullPointerException`, which the outer copy reported as "No predifine information was given!". **Menu item 2 stopped working** | "incorrect", back to the same menu; item 2 works |
| 8 | three arguments `1-2 111 extra` | only exactly two arguments counted as "purchase + card": the card was ignored and asked again | the card from the second argument is used |
| 9 | the input ends (Ctrl+D / Ctrl+Z, end of piped input) | `NoSuchElementException`, exit code 1 | "Come shopping again!", exit code 0 |

One more change of 2026, not a bug but a better flow: answering **N** to "Do you want to save Receipt?" ended the
whole session ("Come shopping again!"). Now it goes on like **Y** does after saving: "Do you want to continue? Y/N",
and Y brings back the menu.

## Project structure

```text
Self-service_checkout_Project/
├── run.sh / run.ps1                  one command for everything (see below)
├── SelfServiceCheckout/              the Eclipse project of 2021 (the folder was "CleverTech", later "SelfServiceCheckcout")
│   ├── pom.xml                       2026: Maven build, the folders of Eclipse are kept
│   ├── mvnw / mvnw.cmd / .mvn/       Maven Wrapper (Maven 3.9.16 is downloaded on the first run)
│   ├── src/
│   │   ├── runner/ApplicationRunner.java
│   │   ├── receipt/Receipt.java
│   │   ├── validator/Validator.java
│   │   ├── database/Products.java
│   │   └── bonuscards/BonusCards.java
│   └── test/                         2026: ValidatorTest, ReceiptTest, SessionTest (whole sessions)
├── site/                             the GitHub Pages page: index.html, capture.py, Capture.java
└── .devcontainer/                    GitHub Codespaces
```

## How to run

**You need:** JDK 11 or newer (checked on 11, 17 and 21). Maven is not needed: `./mvnw` downloads it.

```bash
./run.sh            # Git Bash on Windows, Linux, macOS
```

```powershell
.\run.ps1           # Windows PowerShell 5.1 or PowerShell 7
```

The script builds `SelfServiceCheckout/target/self-service-checkout.jar` and starts the checkout in your terminal.

| Command | What it does |
|---|---|
| `./run.sh` | the checkout, interactive |
| `./run.sh args 1-2_3-6 333` | the checkout with a predefined purchase (and a card) for menu item 3 |
| `./run.sh demo` | three sessions with prepared answers: the list, a receipt with a card, a receipt from arguments |
| `./run.sh test` | 47 tests: `ValidatorTest`, `ReceiptTest` and `SessionTest` (16 whole sessions) |
| `./run.sh build` | only build the jar |
| `./run.sh help` | this list |

`.\run.ps1` takes the same arguments. An unknown mode prints the list and exits with code 1.
`Receipt.txt` is saved into the folder you start the program from (the repository root with the scripts).

### Without the scripts

```bash
cd SelfServiceCheckout
./mvnw package                                   # tests + target/self-service-checkout.jar
java -jar target/self-service-checkout.jar       # the checkout
java -jar target/self-service-checkout.jar 1-2_3-6 333
```

The jar has `Main-Class: runner.ApplicationRunner` in its manifest, like the jar exported from Eclipse in 2021.

### In an IDE

Eclipse: *File → Import → Existing Maven Projects* and choose `SelfServiceCheckout`, or open it as the Eclipse project
it was. IntelliJ IDEA: open `SelfServiceCheckout/pom.xml`. Run `runner.ApplicationRunner`; program arguments for
menu item 3 go into the run configuration.

### Troubleshooting

- **A double click on the jar shows no menu:** it is a console program that reads the keyboard, so start it from a
  terminal (`./run.sh` or `java -jar ...`).
- **"Wrong input!"** for a correct-looking purchase: no spaces, `_` between the parts, a one-digit id 0–8 and a
  quantity of 1–999, e.g. `0-1_8-12`.

## History

| When | What |
|---|---|
| 2021-11-19 ... 2021-11-21 | 9 commits: the project as a test assignment from Cleverteck (the folder was `CleverTech`, here it is shown as `SelfServiceCheckout`; the jar exported from Eclipse is in the later commits). This history lived only in a local clone and was added back to this repository in December 2026 |
| 2023-02-01 | the same files committed again in one go (3 commits, the folder `SelfServiceCheckcout`); the commit `c87cb4b` is the code the page replays the bugs on |
| 2026-12 | the clean-up below: bugs, Maven build, tests, the page |

The five source files and the jar of `c87cb4b` and of the last commit of 2021 are identical byte for byte (checked
by the git hashes of the files).

## 2026 clean-up

**Bugs** (all marked `// fix 2026` in the code, each one covered by a test, see [the table above](#the-bugs-of-2021)):
the stock discount, the `null` in the receipt, the save question, the quantity 0 / overflow / `NumberFormatException`,
the recursive `main(null)`, three arguments, the end of the input. And "N" to the save question goes back to the
menu instead of ending the session.

**Typos**, fixed in the code and in the messages: the folder `SelfServiceCheckcout`, `avaible` → `available`,
`predifine` → `predefined`, `succassfully`, `inccorrect` / `incorect` → `incorrect`, `aplied`, `Shoping`, `Choise`,
`itterator`, `listofProducts`, `returnProductbyId` → `returnProductById`. The rule of the purchase said
`in-quantity_in-quantity_etc` instead of `id-quantity_id-quantity_etc`.

**Infrastructure**
- Maven (`pom.xml` with the folders of Eclipse: `src`, tests in `test`), Maven Wrapper 3.9.16, Java 11 like the jar of 2021.
- `run.sh` / `run.ps1`; JUnit 5 tests: 26 validator cases, 5 receipt calculations, 16 whole sessions. The sessions
  run the program as a separate process (it ends with `System.exit` and keeps one `Scanner` for the whole session).
  Every fix was checked the other way round too: with the fix reverted, a test fails.
- GitHub Actions on Java 11 / 17 / 21: the tests, the demo, sessions with piped input, the executable jar.
  Then it records the sessions (also on the code of 2021) and deploys the page.
- GitHub Codespaces (`.devcontainer/`).

**Housekeeping**
- `JARFileArchive/ExecutableJAR.jar` removed from git: `./mvnw package` builds the same executable jar. The old one
  is still in the history (commit `c87cb4b`).
- The debug `main` of `Validator` (it printed `finalValidation("1-10")`) removed.
- `/* Описание (2026): ... */` above every class (a short description in Russian), `.gitignore` for `target/` and `Receipt.txt`.

## Known issues

These are not bugs, they are how the program is:
- The id of a product is one digit, so the catalogue cannot grow beyond 10 products without changing the input format.
- Money is whole dollars (`int`): every percentage drops the cents.
- The date and time in the receipt are those of the computer the program runs on.
- `Receipt.setTotalPrice` assigns the line total twice inside one expression. It computes the right number, so it is kept as written.

## Credits

- The page uses the fonts Space Grotesk, Courier Prime and DM Mono from Google Fonts (SIL Open Font License).
