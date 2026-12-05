package runner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

/* Описание (2026): целые сессии на кассе — так, как их проходит покупатель: программа запускается отдельным
 * процессом (она завершается через System.exit, а Scanner у неё один на всё время работы), ввод подаётся
 * строками, проверяется напечатанное и код выхода. Каждый тест — сценарий, который в 2023 году работал
 * неправильно, или основной путь. */
@Timeout(60)
class SessionTest {

    @TempDir
    Path workDir;

    private static final class Result {
        final int exit;
        final String out;

        Result(int exit, String out) {
            this.exit = exit;
            this.out = out;
        }
    }

    private Result session(String input, String... args) throws Exception {
        List<String> command = new ArrayList<>();
        command.add(Paths.get(System.getProperty("java.home"), "bin", "java").toString());
        command.add("-cp");
        command.add(Paths.get("target", "classes").toAbsolutePath().toString());
        command.add("runner.ApplicationRunner");
        command.addAll(List.of(args));
        Process process = new ProcessBuilder(command).directory(workDir.toFile()).redirectErrorStream(true).start();
        try (OutputStream stdin = process.getOutputStream()) {
            stdin.write(input.getBytes(StandardCharsets.UTF_8));
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (InputStream stdout = process.getInputStream()) {
            stdout.transferTo(out);
        }
        assertTrue(process.waitFor(30, TimeUnit.SECONDS), "the checkout did not finish");
        return new Result(process.exitValue(), out.toString(StandardCharsets.UTF_8).replace("\r\n", "\n"));
    }

    @Test
    void listOfProductsMarksStockItems() throws Exception {
        Result r = session("1\nY\n4\n");
        assertTrue(r.out.contains("0. MILK - 2$\n"));
        assertTrue(r.out.contains("3. SHRIMP - 10$  Stock item!"));
        assertTrue(r.out.endsWith("Come shopping again!\n"));
        assertEquals(0, r.exit);
    }

    @Test
    void receiptWithStockDiscount() throws Exception {
        Result r = session("2\n1-2_3-6\nN\nN\n");
        assertTrue(r.out.contains(" 2     PORK        25     50 \n 6   SHRIMP        10     54 \n"));
        assertTrue(r.out.contains("TOTAL:            \t  $104"));
    }

    @Test
    void regularProductGetsNoQuantityDiscount() throws Exception {
        // fix 2026: 6 x MILK was 11$ in 2023
        Result r = session("2\n0-6\nN\nN\n");
        assertTrue(r.out.contains(" 6     MILK         2     12 "), r.out);
    }

    @Test
    void bonusCardAfterAWrongNumber() throws Exception {
        Result r = session("2\n1-1\nY\n999\nY\n111\nN\n");
        assertTrue(r.out.contains("This card does not exist!"));
        assertTrue(r.out.contains("Discount:            \t  10%"));
        assertTrue(r.out.contains("TOTAL:            \t  $23"));
    }

    @Test
    void bonusCardQuestionIsRepeatedAfterAWrongAnswer() throws Exception {
        // fix 2026: the receipt ended with "null"
        Result r = session("2\n1-1\nX\nN\nN\n");
        assertFalse(r.out.contains("null"), r.out);
        assertTrue(r.out.contains("TOTAL:            \t  $25"));
    }

    @Test
    void saveQuestionIsRepeatedAfterAWrongAnswer() throws Exception {
        // fix 2026: a wrong answer went back to the menu without saving
        Result r = session("2\n1-1\nN\nX\nY\nN\n");
        assertTrue(r.out.contains("Wrong input. Please, try again\nDo you want to save Receipt? Y/N"), r.out);
        assertTrue(r.out.contains("Receipt was successfully saved!"));
        String saved = Files.readString(workDir.resolve("Receipt.txt"), StandardCharsets.UTF_8);
        assertTrue(saved.contains("CASH RECEIPT"));
        assertTrue(saved.contains("TOTAL:            \t  $25"));
    }

    @Test
    void notSavingGoesBackToTheMenu() throws Exception {
        // fix 2026: "N" to "Do you want to save Receipt?" ended the whole session
        Result r = session("2\n1-1\nN\nN\nY\n1\nN\n");
        assertTrue(r.out.contains("Do you want to save Receipt? Y/N\nDo you want to continue? Y/N\n"), r.out);
        // back in the menu: the list of products is printed after the receipt
        assertTrue(r.out.indexOf("List of available products:") > r.out.indexOf("TOTAL:"), r.out);
        assertTrue(r.out.endsWith("Come shopping again!\n"));
        assertFalse(Files.exists(workDir.resolve("Receipt.txt")));
    }

    @Test
    void wrongQuantitiesAreRejected() throws Exception {
        // fix 2026: 0 -> empty receipt, 999999999 -> -1430941140$, 99999999999 -> NumberFormatException
        for (String purchase : new String[] {"1-0", "8-999999999", "1-99999999999"}) {
            Result r = session("2\n" + purchase + "\nN\n");
            assertTrue(r.out.contains("Wrong input!"), purchase + ": " + r.out);
            assertFalse(r.out.contains("Exception"), purchase + ": " + r.out);
            assertFalse(r.out.contains("TOTAL"), purchase + ": " + r.out);
            assertEquals(0, r.exit);
        }
    }

    @Test
    void receiptFromCommandLineWithCard() throws Exception {
        Result r = session("3\nN\n", "1-2_3-6", "333");
        assertTrue(r.out.contains("Discount:            \t  30%"));
        assertTrue(r.out.contains("TOTAL:            \t  $73"));
    }

    @Test
    void wrongCommandLineCardIsReported() throws Exception {
        Result r = session("3\nY\nN\n", "1-2", "999");
        assertTrue(r.out.contains("Predefined information about card was given incorrect!"));
        assertTrue(r.out.contains("Discount:            \t  NO"));
    }

    @Test
    void cardIsUsedWithThreeArguments() throws Exception {
        // fix 2026: with a third argument the card was ignored and asked again
        Result r = session("3\nN\n", "1-2", "111", "extra");
        assertTrue(r.out.contains("Discount:            \t  10%"), r.out);
        assertFalse(r.out.contains("Do you have bonus card?"), r.out);
    }

    @Test
    void wrongCommandLineReceiptDoesNotBreakTheMenu() throws Exception {
        // fix 2026: main(null) was called again; afterwards menu item 2 failed with
        // "No predefined information was given!" (a NullPointerException caught by the outer copy)
        Result r = session("3\nY\n2\n1-1\nN\nN\n", "abc");
        assertTrue(r.out.contains("User predefined information was given incorrect!"));
        assertFalse(r.out.contains("No predefined information was given!"), r.out);
        assertTrue(r.out.contains("TOTAL:            \t  $25"), r.out);
        // the greeting is printed once: no second copy of the program
        assertEquals(1, r.out.split("Hello! Welcome", -1).length - 1);
    }

    @Test
    void menuItemThreeWithoutArguments() throws Exception {
        Result r = session("3\nY\n4\n");
        assertTrue(r.out.contains("User predefined information wasn't given!"));
        assertEquals(0, r.exit);
    }

    @Test
    void endOfInputEndsTheSessionPolitely() throws Exception {
        // fix 2026: NoSuchElementException and exit code 1
        Result r = session("1\n");
        assertFalse(r.out.contains("Exception"), r.out);
        assertTrue(r.out.endsWith("Come shopping again!\n"));
        assertEquals(0, r.exit);
    }

    @Test
    void wrongMenuItem() throws Exception {
        Result r = session("5\n4\n");
        assertTrue(r.out.contains("Input is invalid. Please, try again"));
        assertEquals(0, r.exit);
    }

    @Test
    void receiptHeader() throws Exception {
        Result r = session("2\n1-1\nN\nN\n");
        assertTrue(r.out.contains("      CASH RECEIPT\n    Supermarket 123\n"));
        assertTrue(r.out.matches("(?s).*Cashier: #1520  Date:\\d{4}-\\d{2}-\\d{2}\n\t\tTime:\\d{2}:\\d{2}\n.*"), r.out);
    }
}
