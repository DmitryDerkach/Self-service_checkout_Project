package validator;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/* Описание (2026): проверка ввода покупки "id-количество_id-количество" регулярными выражениями:
 * firstValidation — несколько позиций через "_", secondValidation — одна позиция. id — одна цифра 0-8
 * (в каталоге Products 9 товаров; программа берёт id как первый символ позиции).
 * fix 2026: убран отладочный main ("1-10" -> true) и добавлена проверка количества (quantityValidation). */
public class Validator {

	// fix 2026: a quantity of 0 gave an empty receipt, 999999999 overflowed int (a total of -1430941140$),
	// a number longer than int crashed the program with NumberFormatException
	public static final int MAX_QUANTITY = 999;

	private static boolean firstValidation(String text) {
		boolean verification = false;
		Pattern pattern = Pattern.compile("(?:[012345678]-[0123456789]+_)+[012345678]-[0123456789]+");
		Matcher matcher  = pattern.matcher(text);
		if (matcher.matches()) {
			verification = true;
		}
		return verification;
	}//method
	
	private static boolean secondValidation(String text) {
		boolean verification = false;
		Pattern pattern = Pattern.compile("(?:[012345678]-[0123456789]+)");
		Matcher matcher  = pattern.matcher(text);
		if (matcher.matches()) {
			verification = true;
		}
		return verification;
	}//method
	
	public static boolean finalValidation(String text) {
		boolean resultOfValidation = false;
		if(firstValidation(text)) {
			resultOfValidation = true;
		}
		if(secondValidation(text)) {
			resultOfValidation = true;
		}
		// fix 2026: the format is right - now every quantity must be 1..MAX_QUANTITY
		if (resultOfValidation && !quantityValidation(text)) {
			resultOfValidation = false;
		}
		return resultOfValidation;
	}//method

	// 2026: called only after the regular expressions, so every part is "digit-digits"
	private static boolean quantityValidation(String text) {
		for (String part : text.split("_")) {
			String quantity = part.substring(2);
			if (quantity.length() > 3 || Integer.parseInt(quantity) < 1 || Integer.parseInt(quantity) > MAX_QUANTITY) {
				return false;
			}
		}
		return true;
	}//method
}
