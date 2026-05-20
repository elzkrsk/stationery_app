package com.stationery.dao;

/**
 * Фабрика DAO-объектов.
 * Паттерн: Factory Method — централизованное создание DAO,
 * что позволит легко заменить реализацию (например, на ORM).
 */
public final class DaoFactory {
    private static final DaoFactory INSTANCE = new DaoFactory();

    // Кэшированные экземпляры (один DAO на тип)
    private final ProductDao  productDao  = new ProductDao();
    private final OrderDao    orderDao    = new OrderDao();
    private final UserDao     userDao     = new UserDao();
    private final CategoryDao categoryDao = new CategoryDao();
    private final SupplierDao supplierDao = new SupplierDao();
    private final CustomerDao customerDao = new CustomerDao();

    private DaoFactory() {}

    public static DaoFactory getInstance() { return INSTANCE; }

    public ProductDao  getProductDao()  { return productDao; }
    public OrderDao    getOrderDao()    { return orderDao; }
    public UserDao     getUserDao()     { return userDao; }
    public CategoryDao getCategoryDao() { return categoryDao; }
    public SupplierDao getSupplierDao() { return supplierDao; }
    public CustomerDao getCustomerDao() { return customerDao; }
}
