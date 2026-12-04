package com.webstore.config;

import com.webstore.domain.Brand;
import com.webstore.domain.Category;
import com.webstore.domain.Client;
import com.webstore.domain.Color;
import com.webstore.domain.Discount;
import com.webstore.domain.Gender;
import com.webstore.domain.Order;
import com.webstore.domain.OrderItem;
import com.webstore.domain.OrderStatus;
import com.webstore.domain.Product;
import com.webstore.domain.ProductVariant;
import com.webstore.domain.Role;
import com.webstore.domain.Size;
import com.webstore.domain.User;
import com.webstore.repository.BrandRepository;
import com.webstore.repository.CategoryRepository;
import com.webstore.repository.ClientRepository;
import com.webstore.repository.ColorRepository;
import com.webstore.repository.DiscountRepository;
import com.webstore.repository.GenderRepository;
import com.webstore.repository.OrderRepository;
import com.webstore.repository.ProductRepository;
import com.webstore.repository.RoleRepository;
import com.webstore.repository.SizeRepository;
import com.webstore.repository.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Loads demo data on the first start, when the roles table is still empty. Disable with SEED_DATA=false. */
@Component
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true", matchIfMissing = true)
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final ClientRepository clientRepository;
    private final GenderRepository genderRepository;
    private final CategoryRepository categoryRepository;
    private final BrandRepository brandRepository;
    private final SizeRepository sizeRepository;
    private final ColorRepository colorRepository;
    private final ProductRepository productRepository;
    private final DiscountRepository discountRepository;
    private final OrderRepository orderRepository;
    private final PasswordEncoder passwordEncoder;

    private final Map<String, Role> roles = new HashMap<>();
    private final Map<String, Gender> genders = new HashMap<>();
    private final Map<String, Category> categories = new HashMap<>();
    private final Map<String, Brand> brands = new HashMap<>();
    private final Map<String, Size> sizes = new HashMap<>();
    private final Map<String, Color> colors = new HashMap<>();
    private final List<Product> products = new ArrayList<>();
    private final Map<Long, ProductVariant> firstVariant = new HashMap<>();

    public DataSeeder(RoleRepository roleRepository, UserRepository userRepository, ClientRepository clientRepository,
                      GenderRepository genderRepository, CategoryRepository categoryRepository,
                      BrandRepository brandRepository, SizeRepository sizeRepository, ColorRepository colorRepository,
                      ProductRepository productRepository, DiscountRepository discountRepository,
                      OrderRepository orderRepository, PasswordEncoder passwordEncoder) {
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.clientRepository = clientRepository;
        this.genderRepository = genderRepository;
        this.categoryRepository = categoryRepository;
        this.brandRepository = brandRepository;
        this.sizeRepository = sizeRepository;
        this.colorRepository = colorRepository;
        this.productRepository = productRepository;
        this.discountRepository = discountRepository;
        this.orderRepository = orderRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (roleRepository.count() > 0) {
            return;
        }
        seedRoles();
        seedLookups();
        seedUsers();
        seedProducts();
        seedDiscounts();
        seedOrders();
        log.info("Seeded demo data: {} products, {} users, {} orders", productRepository.count(),
                userRepository.count(), orderRepository.count());
    }

    private void seedRoles() {
        role(Role.ADMIN, "Runs the store: products, catalog, discounts, orders, clients, reports and users");
        role(Role.CUSTOMER, "Store customer: browse products and place orders");
    }

    private void seedLookups() {
        for (String name : List.of("Men", "Women", "Children")) {
            Gender g = new Gender();
            g.setName(name);
            genders.put(name, genderRepository.save(g));
        }
        String[][] categoryData = {
                {"Shirts", "Formal and casual shirts"}, {"T-Shirts", "Short sleeve tees"},
                {"Pants", "Jeans, chinos and joggers"}, {"Jackets", "Outerwear for every season"},
                {"Dresses", "Day and evening dresses"}, {"Sweaters", "Knitwear and hoodies"}};
        for (String[] c : categoryData) {
            Category category = new Category();
            category.setName(c[0]);
            category.setDescription(c[1]);
            categories.put(c[0], categoryRepository.save(category));
        }
        for (String name : List.of("Nike", "Adidas", "Zara", "Tommy Hilfiger", "Levi's", "H&M", "Puma")) {
            Brand brand = new Brand();
            brand.setName(name);
            brands.put(name, brandRepository.save(brand));
        }
        String[] sizeNames = {"XS", "S", "M", "L", "XL", "XXL"};
        for (int i = 0; i < sizeNames.length; i++) {
            Size size = new Size();
            size.setName(sizeNames[i]);
            size.setSortOrder(i + 1);
            sizes.put(sizeNames[i], sizeRepository.save(size));
        }
        String[][] colorData = {
                {"Black", "#000000"}, {"White", "#FFFFFF"}, {"Red", "#D32F2F"}, {"Blue", "#1976D2"},
                {"Navy", "#1A237E"}, {"Green", "#388E3C"}, {"Grey", "#9E9E9E"}, {"Beige", "#D7CCC8"}};
        for (String[] c : colorData) {
            Color color = new Color();
            color.setName(c[0]);
            color.setHexCode(c[1]);
            colors.put(c[0], colorRepository.save(color));
        }
    }

    private void seedUsers() {
        user("admin", "admin@webstore.com", "admin123", Role.ADMIN);
        client(user("john", "john.doe@example.com", "john123", Role.CUSTOMER), "John", "Doe", "+383 44 111 222",
                "Rruga Agim Ramadani 15", "Prishtina", "10000", "Kosovo");
        client(user("emma", "emma.smith@example.com", "emma123", Role.CUSTOMER), "Emma", "Smith", "+44 20 7946 0958",
                "221B Baker Street", "London", "NW1 6XE", "United Kingdom");
    }

    private void seedProducts() {
        product("NIKE-TS-M-BLK-M", "Nike Dri-FIT Training T-Shirt", "Lightweight sweat-wicking training tee.", "29.99", 120, "Men", "T-Shirts", "Nike", "M", "Black");
        product("NIKE-TS-W-WHT-S", "Nike Essential Women's T-Shirt", "Soft cotton everyday tee.", "27.50", 90, "Women", "T-Shirts", "Nike", "S", "White");
        product("ADI-JKT-M-NVY-L", "Adidas Tiro Track Jacket", "Classic full-zip track jacket with 3-Stripes.", "74.99", 40, "Men", "Jackets", "Adidas", "L", "Navy");
        product("ADI-PNT-M-BLK-M", "Adidas Essentials Jogger Pants", "Tapered fleece joggers.", "49.99", 60, "Men", "Pants", "Adidas", "M", "Black");
        product("ZARA-DRS-W-RED-M", "Zara Midi Wrap Dress", "Flowing midi dress with a wrap neckline.", "59.90", 35, "Women", "Dresses", "Zara", "M", "Red");
        product("ZARA-SHT-M-WHT-L", "Zara Slim Fit Oxford Shirt", "Cotton oxford shirt with button-down collar.", "39.90", 50, "Men", "Shirts", "Zara", "L", "White");
        product("TH-SHT-W-RED-M", "Tommy Hilfiger Signature Polo Shirt", "Slim polo with embroidered flag.", "69.00", 30, "Women", "Shirts", "Tommy Hilfiger", "M", "Red");
        product("TH-JKT-M-NVY-XL", "Tommy Hilfiger Padded Puffer Jacket", "Water-repellent insulated puffer.", "189.00", 15, "Men", "Jackets", "Tommy Hilfiger", "XL", "Navy");
        product("TH-SWT-W-BEI-S", "Tommy Hilfiger Cable Knit Sweater", "Organic cotton cable knit.", "99.00", 20, "Women", "Sweaters", "Tommy Hilfiger", "S", "Beige");
        product("LEV-PNT-M-BLU-L", "Levi's 501 Original Jeans", "The original straight fit jeans.", "89.99", 70, "Men", "Pants", "Levi's", "L", "Blue");
        product("LEV-PNT-W-BLU-S", "Levi's 721 High Rise Skinny Jeans", "High rise skinny jeans with stretch.", "84.99", 55, "Women", "Pants", "Levi's", "S", "Blue");
        product("HM-TS-C-GRN-XS", "H&M Kids Cotton T-Shirt", "Printed cotton jersey tee for kids.", "9.99", 150, "Children", "T-Shirts", "H&M", "XS", "Green");
        product("HM-JKT-C-RED-S", "H&M Kids Rain Jacket", "Waterproof jacket with a hood.", "29.99", 25, "Children", "Jackets", "H&M", "S", "Red");
        product("PUMA-SWT-M-GRY-M", "Puma Essentials Hoodie", "Fleece hoodie with kangaroo pocket.", "54.99", 45, "Men", "Sweaters", "Puma", "M", "Grey");
        product("PUMA-PNT-C-BLK-XS", "Puma Kids Track Pants", "Comfortable track pants for active kids.", "24.99", 40, "Children", "Pants", "Puma", "XS", "Black");
        product("NIKE-JKT-W-BLK-M", "Nike Windrunner Women's Jacket", "Iconic lightweight windbreaker.", "99.99", 3, "Women", "Jackets", "Nike", "M", "Black");
        product("ADI-TS-C-BLU-S", "Adidas Kids 3-Stripes T-Shirt", "Breathable kids tee.", "17.99", 6, "Children", "T-Shirts", "Adidas", "S", "Blue");
        product("ZARA-SWT-W-GRY-L", "Zara Oversized Knit Sweater", "Relaxed fit knit sweater.", "45.90", 30, "Women", "Sweaters", "Zara", "L", "Grey");

        // A few products come in more sizes and colors, each with its own stock.
        variant(1, "S", "Black", 80);
        variant(1, "L", "Black", 100);
        variant(1, "M", "White", 60);
        variant(1, "L", "White", 50);
        variant(5, "S", "Red", 20);
        variant(5, "L", "Red", 15);
        variant(5, "M", "Black", 18);
        variant(10, "M", "Blue", 40);
        variant(10, "XL", "Blue", 30);
        variant(10, "L", "Black", 25);
        variant(14, "L", "Grey", 30);
        variant(14, "XL", "Grey", 20);
        variant(14, "M", "Black", 25);
    }

    private void seedDiscounts() {
        LocalDate today = LocalDate.now();
        discount(8, "25.00", "Winter sale", today.minusDays(10), today.plusDays(20));
        discount(5, "15.00", "Spring collection promo", today.minusDays(3), null);
        discount(3, "10.00", "Launch week (expired)", today.minusDays(60), today.minusDays(30));
    }

    /** Orders spread over the last seven months so the reports have data. After the status come product number / quantity pairs. */
    private void seedOrders() {
        Client john = clientRepository.findAll().get(0);
        Client emma = clientRepository.findAll().get(1);
        order(john, 200, OrderStatus.DELIVERED, 1, 2, 12, 5);
        order(emma, 150, OrderStatus.DELIVERED, 10, 2);
        order(john, 100, OrderStatus.DELIVERED, 3, 1, 6, 1);
        order(emma, 70, OrderStatus.DELIVERED, 11, 1, 2, 1);
        order(john, 45, OrderStatus.DELIVERED, 1, 2, 10, 1);
        order(emma, 40, OrderStatus.DELIVERED, 5, 1, 2, 2);
        order(john, 35, OrderStatus.DELIVERED, 12, 4, 13, 1);
        order(emma, 28, OrderStatus.DELIVERED, 17, 3, 3, 1);
        order(john, 25, OrderStatus.DELIVERED, 8, 1);
        order(emma, 20, OrderStatus.SHIPPED, 17, 3, 14, 1);
        order(john, 15, OrderStatus.DELIVERED, 1, 3, 4, 2);
        order(emma, 12, OrderStatus.CANCELLED, 10, 2);
        order(john, 9, OrderStatus.CONFIRMED, 7, 1, 11, 1);
        order(emma, 6, OrderStatus.SHIPPED, 1, 1, 16, 1);
        order(john, 4, OrderStatus.CONFIRMED, 9, 1, 18, 2);
        order(emma, 2, OrderStatus.DELIVERED, 6, 2, 12, 3);
        order(john, 1, OrderStatus.PENDING, 16, 1);
        order(emma, 0, OrderStatus.PENDING, 5, 1, 2, 1);
    }

    private void role(String name, String description) {
        roles.put(name, roleRepository.save(new Role(name, description)));
    }

    private User user(String username, String email, String password, String role) {
        User user = new User();
        user.setUsername(username);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(password));
        user.setRole(roles.get(role));
        return userRepository.save(user);
    }

    private void client(User user, String first, String last, String phone, String address, String city,
                        String postalCode, String country) {
        Client client = new Client();
        client.setUser(user);
        client.setFirstName(first);
        client.setLastName(last);
        client.setEmail(user.getEmail());
        client.setPhone(phone);
        client.setAddress(address);
        client.setCity(city);
        client.setPostalCode(postalCode);
        client.setCountry(country);
        clientRepository.save(client);
    }

    private void product(String sku, String name, String description, String price, int quantity, String gender,
                         String category, String brand, String size, String color) {
        Product product = new Product();
        product.setSku(sku);
        product.setName(name);
        product.setDescription(description);
        product.setPrice(new BigDecimal(price));
        product.setGender(genders.get(gender));
        product.setCategory(categories.get(category));
        product.setBrand(brands.get(brand));
        // The first variant is the one the seeded orders buy.
        product.addVariant(sizes.get(size), colors.get(color), quantity);
        product.setCreatedAt(LocalDateTime.now().minusDays(210));
        Product saved = productRepository.save(product);
        products.add(saved);
        firstVariant.put(saved.getId(), saved.getVariants().getFirst());
    }

    private void variant(int productNumber, String size, String color, int quantity) {
        Product product = products.get(productNumber - 1);
        product.addVariant(sizes.get(size), colors.get(color), quantity);
        productRepository.save(product);
    }

    private void discount(int productNumber, String percentage, String description, LocalDate start, LocalDate end) {
        Discount discount = new Discount();
        discount.setProduct(products.get(productNumber - 1));
        discount.setPercentage(new BigDecimal(percentage));
        discount.setDescription(description);
        discount.setStartDate(start);
        discount.setEndDate(end);
        discount.setCreatedBy("admin");
        discountRepository.save(discount);
    }

    private void order(Client client, int daysAgo, OrderStatus status, int... productAndQuantity) {
        Order order = new Order();
        order.setClient(client);
        order.setStatus(status);
        order.setShippingAddress(client.getFullAddress());
        LocalDateTime createdAt = LocalDate.now().minusDays(daysAgo).atTime(10 + daysAgo % 8, 15);
        order.setCreatedAt(createdAt);
        order.setUpdatedAt(createdAt.plusHours(2));
        BigDecimal total = BigDecimal.ZERO;
        for (int i = 0; i < productAndQuantity.length; i += 2) {
            Product product = products.get(productAndQuantity[i] - 1);
            int quantity = productAndQuantity[i + 1];
            ProductVariant first = firstVariant.get(product.getId());
            OrderItem item = new OrderItem();
            item.setProduct(product);
            item.setSize(first.getSize());
            item.setColor(first.getColor());
            item.setQuantity(quantity);
            item.setUnitPrice(product.getPrice());
            item.setDiscountPercentage(BigDecimal.ZERO);
            item.setLineTotal(product.getPrice().multiply(BigDecimal.valueOf(quantity)));
            order.addItem(item);
            total = total.add(item.getLineTotal());
        }
        order.setTotalAmount(total);
        orderRepository.save(order);
    }
}
