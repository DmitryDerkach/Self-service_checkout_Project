package receipt;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import database.Products;

/* Описание (2026): расчёт позиций чека: цена, сумма, скидка 10% на акционный товар больше 5 штук. */
class ReceiptTest {

    // the same calls ApplicationRunner.generateReceipt makes for one part "id-quantity"
    private static Receipt receipt(String... parts) {
        Receipt receipt = new Receipt();
        for (String part : parts) {
            String id = part.charAt(0) + "";
            receipt.setProducts(id, Products.returnProductById(id));
            receipt.setQuantity(id, part.substring(2));
            receipt.setPrice(id);
            receipt.setTotalPrice(id);
        }
        return receipt;
    }

    @Test
    void stockItemMoreThanFiveGetsTenPercent() {
        // SHRIMP (id 3) is a stock item: 6 x 10$ = 60$ - 10% = 54$
        assertEquals(54, receipt("3-6").getTotalPrice(3));
    }

    @Test
    void stockItemFiveOrLessHasNoDiscount() {
        assertEquals(50, receipt("3-5").getTotalPrice(3));
    }

    @Test
    void regularItemHasNoDiscountEvenMoreThanFive() {
        // fix 2026: MILK (id 0) is not a stock item - in 2021 it got 10% too: 6 x 2$ = 12$ -> 11$
        assertEquals(12, receipt("0-6").getTotalPrice(0));
    }

    @Test
    void theSameIdTwiceAddsTheQuantity() {
        // 1-3_1-3 = six PORK (stock item): 150$ - 10% = 135$
        Receipt receipt = receipt("1-3", "1-3");
        assertEquals(6, receipt.getQuantity(1));
        assertEquals(25, receipt.getPrice(1));
        assertEquals(135, receipt.getTotalPrice(1));
        assertEquals("PORK", receipt.getDescription(1));
    }

    @Test
    void otherProductsStayEmpty() {
        Receipt receipt = receipt("1-2");
        for (int i = 0; i < Products.values().length; i++) {
            if (i != 1) {
                assertEquals(0, receipt.getQuantity(i));
            }
        }
    }
}
