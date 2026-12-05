package runner;

import java.io.IOException;
import java.io.PrintStream;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Scanner;
import validator.*;
import bonuscards.BonusCards;
import database.Products;
import receipt.Receipt;

/* Описание (2026): касса самообслуживания — точка входа и весь диалог с покупателем в консоли.
 * Меню: 1 — список товаров, 2 — чек по вводу "id-количество_id-количество", 3 — чек из аргументов командной
 * строки (args[0] — товары, args[1] — номер бонусной карты), 4 — выход. Чек: позиции (Receipt), скидка
 * по бонусной карте (BonusCards), печать и сохранение в Receipt.txt.
 * fix 2026: опечатки в именах методов и сообщениях исправлены (avaible -> available, predifine -> predefined,
 * Shoping -> Shopping, Choise -> Choice, itterator -> iterator, succassfully, inccorrect, aplied, incorect). */
public class ApplicationRunner {
	static Scanner scanner = new Scanner(System.in);
	static String[] argsValueContainer = null;
	public static void main(String[] args) {
		argsValueContainer = args;
		System.out.println("Hello! Welcome to the self-service checkout. Please select one of the available numbers below:");
			do {
				showStoreAvailableOptions();
				String userMainInput = readLine();
				switch (userMainInput) {
					case "1" : {
						showListOfProducts();
						showUserAvailableOptions();
						break;
					}//case 1
					case "2" : {
						Receipt generatedReceipt = generateReceipt();
						String formedReceipt = outputReceipt(generatedReceipt, userMainInput);
						saveOrNotChoice(formedReceipt);
						break;
					}//case 2
					case "3" : {
						// fix 2026: argsValueContainer instead of args (see generateReceipt(String))
						if (argsValueContainer == null || argsValueContainer.length == 0) {
							System.out.println("User predefined information wasn't given!");
							showUserAvailableOptions();
							break;
						} else {
							try {
								Receipt generatedReceipt = generateReceipt(argsValueContainer[0]);
								// fix 2026: an incorrect argument gives no receipt - back to the menu
								if (generatedReceipt == null) {
									break;
								}
								String formedReceipt = outputReceipt(generatedReceipt, userMainInput);
								saveOrNotChoice(formedReceipt);
							} catch (NullPointerException e) {
								System.out.println("No predefined information was given!");
								showUserAvailableOptions();
							} 
						}
						break;
					}//case3
					case "4" : {
						endOfShopping();
					}//case4
					default : {
						System.out.println("Input is invalid. Please, try again");
					}//default
				}
			} while (true);	
	}//main
		
	private static void saveReceipt(String generatedReceipt) {
        try(PrintStream printStream = new PrintStream("Receipt.txt", "UTF-8")) {
            printStream.println(generatedReceipt);
            System.out.println("Receipt was successfully saved!");
        }
        catch(IOException ex){
            System.out.println(ex.getMessage());
        }  
	}//method

	private static void showListOfProducts() {
		System.out.println("List of available products:");
		for (Products iterator: Products.values()) {
				if (iterator.isStock()) {
					System.out.println(iterator.ordinal() + ". " + iterator.toString() + " - " + iterator.getPrice() + "$" + "  " + "Stock item!");
				} else {
					System.out.println(iterator.ordinal() + ". " + iterator.toString() + " - " + iterator.getPrice() + "$");
				}
		}
	}//method
	
	private static void endOfShopping() {
		System.out.println("Come shopping again!");
		System.exit(0);
	}//method
	
	private static Receipt generateReceipt() {
		String customerInput = userInputForReceiptValidation();
		String [] separatedParts = customerInput.split("_");
		Receipt receipt = new Receipt();
		for (int i = 0; i < separatedParts.length; i++) {
			receipt.setProducts(separatedParts[i].charAt(0) + "", Products.returnProductById(separatedParts[i].charAt(0) + ""));
			receipt.setQuantity(separatedParts[i].charAt(0) + "", separatedParts[i].substring(2, separatedParts[i].length()));
			receipt.setPrice(separatedParts[i].charAt(0) + "");
			receipt.setTotalPrice(separatedParts[i].charAt(0) + "");
		}
		return receipt;
	}//method
	
	private static Receipt generateReceipt(String commandLineData) {
		if (!Validator.finalValidation(commandLineData)) {
			System.out.println("User predefined information was given incorrect!");
			showUserAvailableOptions();
			// fix 2026: was ApplicationRunner.main(null) - a second copy of the program inside the first one,
			// with args == null: every later use of the arguments threw NullPointerException, which the
			// catch of the outer copy reported as "No predefined information was given!" - after that even
			// menu item 2 did not work. Now: no receipt, back to the same menu.
			return null;
		}
		String [] separatedParts = commandLineData.split("_");
		Receipt receipt = new Receipt();
		for (int i = 0; i < separatedParts.length; i++) {
			receipt.setProducts(separatedParts[i].charAt(0) + "", Products.returnProductById(separatedParts[i].charAt(0) + ""));
			receipt.setQuantity(separatedParts[i].charAt(0) + "", separatedParts[i].substring(2, separatedParts[i].length()));
			receipt.setPrice(separatedParts[i].charAt(0) + "");
			receipt.setTotalPrice(separatedParts[i].charAt(0) + "");
		}
		return receipt;
	}//method
	
	private static String outputReceipt(Receipt generatedReceipt, String userInput) {
		String receipt = null;
		
		String separator = "-------------------------------";
		
		String header = String.format("      CASH RECEIPT\n"
				+ "    Supermarket 123\n"
				+ "12, Milkyway galaxy/ Earth\n"
				+ "Tel: 123-456-7890\n"
				+ "Cashier: #1520  Date:%tF\n"
				+ "		Time:%tR", LocalDate.now(), LocalTime.now());
		
		String description = "QTY  DESCRIPTION  PRICE  TOTAL";
		
		StringBuffer body = new StringBuffer();
		String bodypart = null;
			for (int i = 0; i < Products.values().length; i++) {
				if (generatedReceipt.getQuantity(i) == 0) {
					continue;
				} else {
					bodypart = String.format("%2d %8s %9d %6d ",
					generatedReceipt.getQuantity(i),
					generatedReceipt.getDescription(i),
					generatedReceipt.getPrice(i),
					generatedReceipt.getTotalPrice(i));
					body.append(bodypart + "\n");
				}
			}
			
		String 	footer =  bonusCardInfluence(generatedReceipt, userInput);
			
		receipt = separator + "\n" + header + "\n" + separator + "\n" + 
			      description + "\n" + body + separator + "\n" + footer;

		System.out.println(receipt);

		return receipt;
	}//method
	
	private static String bonusCardInfluence(Receipt receipt, String userInput) {
		String footer = null;
		int sumOfAllProducts = 0;
		for (int i = 0; i < Products.values().length; i++) {
			if (receipt.getQuantity(i) == 0) {
				continue;
			} else {
				sumOfAllProducts += receipt.getTotalPrice(i);
			}
		}
		/*Блок для обработки командной строки*/
		// fix 2026: ">= 2" instead of "== 2" - with three arguments the card from args[1] was ignored
	outer: {if (argsValueContainer.length >= 2 && Integer.valueOf(userInput) == 3) {
			if(!bonusCardValidation(argsValueContainer[1])) {
				System.out.println("Predefined information about card was given incorrect! You can continue, but bonus card won't be applied!");
				showUserAvailableOptions();
				footer = String.format("Intermediate amount:      $%d\n"
									 + "Discount:            	  NO\n"
									 + "TOTAL:            	  $%d", sumOfAllProducts, sumOfAllProducts);
				break outer;
			}
			int DiscountValue = BonusCards.getDiscountValue(argsValueContainer[1]);
			footer = String.format("Intermediate amount:      $%d\n"
        			 			 + "Discount:            	  %d%%\n"
        			 			 + "TOTAL:            	  $%d", sumOfAllProducts, DiscountValue, sumOfAllProducts -
        			 (DiscountValue * sumOfAllProducts)/100);
		} else { 
			if (argsValueContainer.length == 1 && Integer.valueOf(userInput) == 3) {
				footer = String.format("Intermediate amount:      $%d\n"
			 						 + "Discount:            	  NO\n"
			 			             + "TOTAL:            	  $%d", sumOfAllProducts, sumOfAllProducts);
			} else {
				// fix 2026: an answer other than Y/N printed "try again", but did not ask again: the footer stayed
				// null and the receipt ended with the word "null". Now the question is repeated.
				do {
				System.out.println("Do you have bonus card? Y/N");
				String input = readLine();
				switch (input) {
					case "Y": {
						StringBuilder customerInput = new StringBuilder();
						do {
							System.out.println("Please, insert ID of your bonus card");
							customerInput.append (readLine());
							if (!bonusCardValidation(customerInput.toString())) {
								System.out.println("This card does not exist!");
								showUserAvailableOptions();
								customerInput.delete(0, customerInput.length());
							} else {
								break;
							}
						} while(true);
						int DiscountValue = BonusCards.getDiscountValue(customerInput.toString());
						footer = String.format("Intermediate amount:      $%d\n"
					             			 + "Discount:            	  %d%%\n"
					             			 + "TOTAL:            	  $%d", sumOfAllProducts, DiscountValue, sumOfAllProducts -
					             			 (DiscountValue * sumOfAllProducts)/100);
						break;	
					}
					case "N": {
						footer = String.format("Intermediate amount:      $%d\n"
			        			 			+ "Discount:            	  NO\n"
			        			 			+ "TOTAL:            	  $%d", sumOfAllProducts, sumOfAllProducts);
						break;
					}
					default: {
						System.out.println("Wrong input. Please, try again");
					}
				}//switch
				} while (footer == null);
			}//inner else
		}//outer else
	}//outer
		return footer;
	}//method
	
	private static void showUserAvailableOptions() {
		do {
			System.out.println("Do you want to continue? Y/N");
			String input = readLine();
			switch (input) {
				case "Y": {
					return;
				}
				case "N": {
					endOfShopping();
				}
				default: {
					System.out.println("Wrong input. Please, try again");
				}
			}
		} while (true);
	}//method
	
	private static void showStoreAvailableOptions() {
		System.out.println("1. Print list of all products\n"
				+ "2. Generate purchase receipt\n"
				+ "3. Generate purchase receipt from user-predefined input\n"
				+ "4. Exit");
	}//method
	
	private static void saveOrNotChoice(String generatedReceipt) {
		// fix 2026: the question is repeated after a wrong answer (it printed "try again" and went back to
		// the menu - the receipt was neither saved nor asked about again)
		do {
		System.out.println("Do you want to save Receipt? Y/N");
		String input = readLine();
		switch (input) {
			case "Y": {
				saveReceipt(generatedReceipt);
				showUserAvailableOptions();
				return;
			}
			case "N": {
				// fix 2026: "N" (do not save) ended the whole session with "Come shopping again!";
				// now it continues like "Y" does after saving: "Do you want to continue?" -> the menu
				showUserAvailableOptions();
				return;
			}
			default: {
				System.out.println("Wrong input. Please, try again");
			}
		}
		} while (true);
	}//method
	
	private static void generateReceiptDescription() {
		System.out.println("Please, fill out the form according to the rule below:\n"
				+ "id-quantity_id-quantity_etc\n"
				+ "id - identification number according to list of available products\n"
				// fix 2026: the limit of the quantity is checked by Validator now
				+ "quantity - number of particular product that you want to buy (1-" + Validator.MAX_QUANTITY + ")\n"
				+ "_ - separator which allows the program to process your request\n\n"
				+ "Please, form your Receipt:");
	}//method
	
	private static String userInputForReceiptValidation() {
		StringBuilder customerInput = new StringBuilder();
		do {
			generateReceiptDescription();
			customerInput.append (readLine());
			if (!Validator.finalValidation(customerInput.toString())) {
				System.out.println("Wrong input!");
				showUserAvailableOptions();
				customerInput.delete(0, customerInput.length());
			} else {
				break;
			}
		} while (true);
		return customerInput.toString();
	}//method
	
	// fix 2026: every scanner.nextLine() goes through here. When the input ends (Ctrl+D / Ctrl+Z, or piped
	// input is over) nextLine() threw NoSuchElementException and the program crashed with a stack trace;
	// now it says goodbye like menu item 4.
	private static String readLine() {
		if (!scanner.hasNextLine()) {
			endOfShopping();
		}
		return scanner.nextLine();
	}//method

	private static boolean bonusCardValidation(String cardNumber) {
		boolean cardValidation = false;
		BonusCards [] arrayOfCards = BonusCards.values();
		for (int i = 0; i < BonusCards.values().length; i++) {
			try {
				if (Integer.valueOf(cardNumber) == arrayOfCards[i].getUniqueNum()) {
					cardValidation = true;
					break;
				}
			} catch (Exception e) {
				break;
			}
		}//for
		return cardValidation;	
	}//method
	
}//class
