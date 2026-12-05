package receipt;

import database.Products;

/* Описание (2026): чек — по одной ячейке на каждый товар каталога (индекс = id товара): товар, количество,
 * цена и сумма позиции. Повторный ввод того же id добавляет количество (1-2_1-3 = 5 штук).
 * fix 2026: опечатка listofProducts -> listOfProducts. */
public class Receipt {

	private Products [] listOfProducts = new Products[Products.values().length];
	private int [] quantityOfProducts = new int[Products.values().length];
	private int [] priceOfProducts = new int[Products.values().length];
	private int [] totalPriceOfProducts = new int[Products.values().length];
	
	
	public Receipt() {

	}
	
	public void setProducts(String cellOfArray, Products products) {
		listOfProducts[Integer.valueOf(cellOfArray)] = products;
	}

	public void setQuantity(String cellOfArray, String value) {
		quantityOfProducts[Integer.valueOf(cellOfArray)] += Integer.valueOf(value);
	}
	
	public void setPrice (String cellOfArray) {
		priceOfProducts[Integer.valueOf(cellOfArray)] = Products.returnProductById(cellOfArray).getPrice();
	}
	
	public void setTotalPrice(String cellOfArray) {
		int checkQuantityNumber = getQuantity(Integer.valueOf(cellOfArray));
		/*10% скидка*/
		// fix 2026: the 10% discount was given for any product bought more than 5 times, and the mark
		// "Stock item!" in the list of products changed nothing. Now: only stock items (isStock()), more than 5.
		// (The line below assigns totalPriceOfProducts twice inside one expression - it computes
		// price * quantity - price * quantity / 10 correctly, so it is kept as written.)
		if (checkQuantityNumber > 5 && Products.returnProductById(cellOfArray).isStock()) {
			totalPriceOfProducts[Integer.valueOf(cellOfArray)] = getPrice(Integer.valueOf(cellOfArray)) * getQuantity(Integer.valueOf(cellOfArray)) - 
			(totalPriceOfProducts[Integer.valueOf(cellOfArray)] = getPrice(Integer.valueOf(cellOfArray)) * getQuantity(Integer.valueOf(cellOfArray))/10);
		} else {
			totalPriceOfProducts[Integer.valueOf(cellOfArray)] = getPrice(Integer.valueOf(cellOfArray)) * getQuantity(Integer.valueOf(cellOfArray));
		}
		
	}
	
	
	////////////////
	

	public int getQuantity (int cellOfArray) {
		return quantityOfProducts[cellOfArray];
	}
	
	public String getDescription (int cellOfArray) {
		return listOfProducts[cellOfArray].toString();
	}
	
	public int getPrice (int cellOfArray) {
		return priceOfProducts[cellOfArray];
	}
	
	public int getTotalPrice(int cellOfArray) {
		return totalPriceOfProducts[cellOfArray];
	}
	

}
