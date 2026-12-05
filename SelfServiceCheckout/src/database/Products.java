package database;

/* Описание (2026): «база данных» магазина — каталог из 9 товаров: цена в долларах и признак акционного
 * товара (isStock, в списке — "Stock item!": на него действует скидка 10% при покупке больше 5 штук).
 * id товара — его порядковый номер (ordinal), returnProductById ищет по нему.
 * fix 2026: опечатка returnProductbyId -> returnProductById. */
public enum Products {
	MILK(2, false),
	PORK(25, true),
	EGG(3, false),
	SHRIMP(10, true),
	LOBSTER(40, true),
	KAMUT(12, false),
	WALNUTS(12, false),
	ALMONDS(15, false),
	GREEN(7, false);
	
	private int price;
	private boolean isStock;
	
	private Products(int price, boolean isStock) {
		this.price = price;
		this.isStock = isStock;
	}

	public int getPrice() {
		return price;
	}

	public boolean isStock() {
		return isStock;
	}
	
	public static Products returnProductById (String i) {
		Products[] arrayOfProducts = Products.values();
		return arrayOfProducts[Integer.valueOf(i)];
	}
	
}