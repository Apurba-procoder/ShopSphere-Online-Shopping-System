package com.shopsphere.config;

import com.shopsphere.catalog.entity.Category;
import com.shopsphere.catalog.entity.Inventory;
import com.shopsphere.catalog.entity.Product;
import com.shopsphere.catalog.repository.CategoryRepository;
import com.shopsphere.catalog.repository.InventoryRepository;
import com.shopsphere.catalog.repository.ProductRepository;
import com.shopsphere.user.entity.SellerProfile;
import com.shopsphere.user.entity.User;
import com.shopsphere.user.entity.UserAddress;
import com.shopsphere.user.repository.SellerProfileRepository;
import com.shopsphere.user.repository.UserAddressRepository;
import com.shopsphere.user.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final SellerProfileRepository sellerProfileRepository;
    private final UserAddressRepository addressRepository;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final InventoryRepository inventoryRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository,
                           SellerProfileRepository sellerProfileRepository,
                           UserAddressRepository addressRepository,
                           CategoryRepository categoryRepository,
                           ProductRepository productRepository,
                           InventoryRepository inventoryRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.sellerProfileRepository = sellerProfileRepository;
        this.addressRepository = addressRepository;
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.inventoryRepository = inventoryRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        if (userRepository.count() > 0) {
            ensureDemoCustomer();
            return; // Already initialized
        }

        // 1. Seed Administrator (admin@shopsphere.local / Admin@123)
        User admin = new User(
                "admin@shopsphere.local",
                "9999900001",
                passwordEncoder.encode("Admin@123"),
                "Apurba Kayet (Administrator)",
                User.Role.ROLE_ADMIN,
                User.AccountStatus.ACTIVE
        );
        userRepository.save(admin);

        // 2. Seed Approved Seller (seller.electronics@shopsphere.local / Seller@123)
        User seller = new User(
                "seller.electronics@shopsphere.local",
                "9999900002",
                passwordEncoder.encode("Seller@123"),
                "Apex Electronics India",
                User.Role.ROLE_SELLER,
                User.AccountStatus.ACTIVE
        );
        seller = userRepository.save(seller);

        SellerProfile sellerProfile = new SellerProfile();
        sellerProfile.setUser(seller);
        sellerProfile.setStoreName("Apex Tech Store");
        sellerProfile.setStoreDescription("Authorized dealer of premier electronic appliances, audio equipment, home gadgets, and lifestyle apparel.");
        sellerProfile.setGstinOrId("19AAAAA0000A1Z5");
        sellerProfileRepository.save(sellerProfile);

        // 3. Seed Verified Customer (customer.apurba@gmail.com / Customer@123)
        User customer = new User(
                "customer.apurba@gmail.com",
                "9876543210",
                passwordEncoder.encode("Customer@123"),
                "Apurba Kayet",
                User.Role.ROLE_CUSTOMER,
                User.AccountStatus.ACTIVE
        );
        customer = userRepository.save(customer);

        UserAddress address = new UserAddress();
        address.setUser(customer);
        address.setRecipientName("Apurba Kayet");
        address.setPhone("9876543210");
        address.setAddressLine1("Sector V, Salt Lake");
        address.setAddressLine2("Near Techno Main Salt Lake Campus");
        address.setCity("Kolkata");
        address.setState("West Bengal");
        address.setPostalCode("700091");
        address.setCountry("India");
        address.setIsDefault(true);
        addressRepository.save(address);

        // 4. Seed Product Categories (D2)
        Category catElectronics = categoryRepository.save(new Category("Electronics & Gadgets", "electronics"));
        Category catFashion = categoryRepository.save(new Category("Fashion & Apparel", "fashion"));
        Category catHome = categoryRepository.save(new Category("Home & Kitchen", "home-kitchen"));
        Category catLifestyle = categoryRepository.save(new Category("Lifestyle & Fitness", "lifestyle-fitness"));
        Category catBooks = categoryRepository.save(new Category("Books & Stationery", "books"));

        // 5. Seed Catalog Products (D2 & D3)
        // Electronics
        createProduct(seller, catElectronics, "SKU-AUDIO-001", "Sony WH-1000XM5 Wireless Headphones",
                "Industry-leading noise canceling with two processors and 8 microphones for unprecedented noise cancellation. Crystal-clear hands-free calling with 4 beamforming microphones.",
                new BigDecimal("29990.00"), "Sony",
                "https://images.unsplash.com/photo-1505740420928-5e560c06d30e?w=600&q=80", 25);

        createProduct(seller, catElectronics, "SKU-KEYB-002", "Logitech MX Mechanical Wireless Keyboard",
                "Low-profile mechanical switches deliver next-level typing feel. Tactile quiet switches with smart illumination and multi-device Bluetooth connectivity.",
                new BigDecimal("12495.00"), "Logitech",
                "https://images.unsplash.com/photo-1587829741301-dc798b83add3?w=600&q=80", 15);

        createProduct(seller, catElectronics, "SKU-WATCH-003", "Apple Watch Series 9 GPS 45mm",
                "Powerful sensors for advanced health and fitness tracking. S9 SiP enables a super-bright display and a magical new way to interact with your Apple Watch.",
                new BigDecimal("41900.00"), "Apple",
                "https://images.unsplash.com/photo-1523275335684-37898b6baf30?w=600&q=80", 8);

        // Fashion
        createProduct(seller, catFashion, "SKU-SHOES-004", "Nike Air Max 270 Lifestyle Sneakers",
                "Boasts Nike's biggest heel Air unit yet for a super-soft ride that feels as impossible as it looks. Engineered mesh upper for breathability and comfort.",
                new BigDecimal("13995.00"), "Nike",
                "https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=600&q=80", 18);

        createProduct(seller, catFashion, "SKU-JACKET-007", "Levi's Classic Trucker Denim Jacket",
                "A timeless staple crafted from durable 100% cotton denim. Features welt side pockets, button-flap chest pockets, and side hem adjusters.",
                new BigDecimal("4599.00"), "Levi's",
                "https://images.unsplash.com/photo-1576995853123-5a10305d93c0?w=600&q=80", 20);

        // Home & Kitchen
        createProduct(seller, catHome, "SKU-COFFEE-005", "De'Longhi Dedica Pump Espresso Maker",
                "Traditional pump espresso machine in a compact 15cm width. 15 bar professional pressure and adjustable cappuccino milk frothing wand.",
                new BigDecimal("22500.00"), "De'Longhi",
                "https://images.unsplash.com/photo-1517668808822-9ebb02f2a0e6?w=600&q=80", 10);

        createProduct(seller, catHome, "SKU-COOK-008", "Prestige Deluxe Stainless Steel Induction Pressure Cooker",
                "High quality 304 grade stainless steel pressure cooker with pressure indicator, safety valve, and ergonomic stay-cool handle.",
                new BigDecimal("2850.00"), "Prestige",
                "https://images.unsplash.com/photo-1584269600464-37b1b58a9fe7?w=600&q=80", 35);

        // Lifestyle & Fitness
        createProduct(seller, catLifestyle, "SKU-FIT-009", "Manduka PRO Ultra-Dense Yoga Mat 6mm",
                "Engineered for yoga, Pilates, and general fitness. High-density cushion protects joints while closed-cell surface keeps moisture and sweat out.",
                new BigDecimal("5999.00"), "Manduka",
                "https://images.unsplash.com/photo-1601925260368-ae2f83cf8b7f?w=600&q=80", 12);

        createProduct(seller, catLifestyle, "SKU-BOTTLE-010", "Hydro Flask 32 oz Wide Mouth Vacuum Insulated",
                "TempShield double-wall vacuum insulation keeps beverages cold up to 24 hours or hot up to 12 hours. Pure taste, no flavor transfer.",
                new BigDecimal("3499.00"), "Hydro Flask",
                "https://images.unsplash.com/photo-1602143407151-7111542de6e8?w=600&q=80", 40);

        // Books
        createProduct(seller, catBooks, "SKU-BOOK-006", "Designing Data-Intensive Applications",
                "The definitive guide to the architecture of distributed systems, storage engines, stream processing, transactions, and reliable data architectures by Martin Kleppmann.",
                new BigDecimal("1850.00"), "O'Reilly",
                "https://images.unsplash.com/photo-1544947950-fa07a98d237f?w=600&q=80", 30);
    }

    private void createProduct(User seller, Category category, String sku, String name, String desc,
                               BigDecimal price, String brand, String imageUrl, int stock) {
        Product product = new Product();
        product.setSeller(seller);
        product.setCategory(category);
        product.setSku(sku);
        product.setName(name);
        product.setDescription(desc);
        product.setPrice(price);
        product.setBrand(brand);
        product.setMainImageUrl(imageUrl);
        product.setStatus(Product.ProductStatus.ACTIVE);

        Inventory inventory = new Inventory();
        inventory.setProduct(product);
        inventory.setAvailableQty(stock);
        inventory.setReservedQty(0);
        inventory.setReorderLevel(5);

        product.setInventory(inventory);
        productRepository.save(product);
    }

    private void ensureDemoCustomer() {
        userRepository.findByEmail("customer.apurba@gmail.com").ifPresentOrElse(
                existing -> {
                    existing.setFullName("Apurba Kayet");
                    existing.setPasswordHash(passwordEncoder.encode("Customer@123"));
                    existing.setAccountStatus(User.AccountStatus.ACTIVE);
                    existing.setRole(User.Role.ROLE_CUSTOMER);
                    User saved = userRepository.save(existing);
                    syncDemoCustomerAddress(saved);
                },
                () -> userRepository.findByEmail("customer.john@gmail.com").ifPresentOrElse(
                legacy -> {
                    legacy.setEmail("customer.apurba@gmail.com");
                    legacy.setFullName("Apurba Kayet");
                    legacy.setPasswordHash(passwordEncoder.encode("Customer@123"));
                    legacy.setAccountStatus(User.AccountStatus.ACTIVE);
                    User saved = userRepository.save(legacy);
                    syncDemoCustomerAddress(saved);
                },
                () -> {
                    User customer = new User(
                            "customer.apurba@gmail.com",
                            "9876543210",
                            passwordEncoder.encode("Customer@123"),
                            "Apurba Kayet",
                            User.Role.ROLE_CUSTOMER,
                            User.AccountStatus.ACTIVE
                    );
                    customer = userRepository.save(customer);

                    UserAddress address = new UserAddress();
                    address.setUser(customer);
                    address.setRecipientName("Apurba Kayet");
                    address.setPhone("9876543210");
                    address.setAddressLine1("Sector V, Salt Lake");
                    address.setAddressLine2("Near Techno Main Salt Lake Campus");
                    address.setCity("Kolkata");
                    address.setState("West Bengal");
                    address.setPostalCode("700091");
                    address.setCountry("India");
                    address.setIsDefault(true);
                    addressRepository.save(address);
                }
        ));
    }

    private void syncDemoCustomerAddress(User customer) {
        addressRepository.findByUserIdOrderByCreatedAtDesc(customer.getId()).stream()
                .filter(addr -> "John Doe".equalsIgnoreCase(addr.getRecipientName()))
                .forEach(addr -> {
                    addr.setRecipientName("Apurba Kayet");
                    addressRepository.save(addr);
                });
    }
}
