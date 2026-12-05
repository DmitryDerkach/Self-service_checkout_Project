package validator;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/* Описание (2026): проверка формата покупки "id-количество_id-количество" и (fix 2026) диапазона количества. */
class ValidatorTest {

    @ParameterizedTest
    @ValueSource(strings = {"1-2", "0-1", "8-999", "1-2_3-6", "1-2_1-3", "0-1_1-1_2-1_3-1_4-1_5-1_6-1_7-1_8-1", "3-007"})
    void validPurchases(String input) {
        assertTrue(Validator.finalValidation(input));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "abc", "1", "1-", "-2", "1-2_", "_1-2", "1_2", "9-1", "12-1", "1--2", "1-2 3-4", "1-a"})
    void wrongFormat(String input) {
        assertFalse(Validator.finalValidation(input));
    }

    @ParameterizedTest
    @ValueSource(strings = {"1-0", "1-1000", "8-999999999", "1-99999999999", "1-2_3-0", "1-0000"})
    void quantityOutOfRange(String input) {
        // fix 2026: 0 gave an empty receipt, big numbers overflowed int or crashed with NumberFormatException
        assertFalse(Validator.finalValidation(input));
    }
}
