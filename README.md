# 🛒 ShopSphere — Online Shopping System

A full-stack **Online Shopping System** built with **Java**, **Spring Boot**, and **Thymeleaf**. ShopSphere delivers a complete e-commerce experience with separate **Customer**, **Seller**, and **Admin** modules — including product catalogue, shopping cart, wishlist, checkout, mock payment gateway, order tracking, inventory management, and review system.

---

## ✨ Features

### 🛍️ Customer Module
- Browse & search product catalogue with category filters
- View detailed product pages with images, pricing & stock status
- Add to cart / wishlist with quantity management
- Secure checkout with address selection & delivery fee calculation
- Mock payment gateway (simulates success/failure)
- Order history with detailed order view
- Real-time shipment tracking with status timeline
- Submit verified purchase reviews (1–5 star rating)
- Profile & address management

### 📦 Seller Module
- Register as a seller with business details
- Create, edit & manage product listings (with image upload)
- View orders containing own products
- Dashboard with sales overview
- Listings go through admin approval workflow

### 🔧 Admin Module
- Comprehensive admin dashboard with statistics
- User management (activate/disable/lock accounts)
- Seller approval workflow
- Product approval & catalogue management
- Order monitoring across all sellers
- Shipment status simulator (advance shipments through lifecycle)
- Payment audit trail
- Review moderation (hide/restore reviews)
- Category management
- Inventory oversight
- Sales reports

### 🔐 Security
- Role-based access control (`CUSTOMER`, `SELLER`, `ADMIN`)
- BCrypt password hashing
- Spring Security with CSRF protection
- Account lockout after consecutive failed logins
- Session management & secure logout

---

## 🛠️ Tech Stack

| Layer | Technology |
|---|---|
| **Language** | Java 17 |
| **Framework** | Spring Boot 3.3.5 |
| **Web** | Spring MVC |
| **Templating** | Thymeleaf |
| **Security** | Spring Security |
| **ORM** | JPA / Hibernate 6 |
| **Database** | H2 (dev) / MySQL (production) |
| **Build** | Apache Maven |
| **Frontend** | HTML5, CSS3, Bootstrap 5, JavaScript |

---

## 📁 Project Structure

```
com.shopsphere
├── config/          # Security, MVC & data initializer configuration
├── user/            # Authentication, registration, profile & address management
├── catalog/         # Product listings, categories, inventory & file uploads
├── cart/            # Shopping cart & wishlist
├── order/           # Checkout, order creation & order lifecycle
├── payment/         # Mock payment gateway & transaction management
├── delivery/        # Shipment tracking & delivery status
├── review/          # Product reviews & moderation
├── admin/           # Admin dashboard, audit events & notifications
└── security/        # Custom auth handlers & security utilities
```

---

## 🚀 Getting Started

### Prerequisites

- **Java 17** or higher — [Download](https://adoptium.net/)
- **Maven 3.8+** (or use the included Maven wrapper)
- **MySQL 8** *(optional — H2 embedded database is used by default)*

### Run with H2 (default — no database setup needed)

```bash
# Clone the repository
git clone https://github.com/<your-username>/ShopSphere-Online-Shopping-System.git
cd ShopSphere-Online-Shopping-System

# Build & run
./mvnw clean package -DskipTests
java -jar target/shopsphere-0.0.1-SNAPSHOT.jar
```

The application starts at **http://localhost:8080**

### Run with MySQL (production profile)

1. Create a MySQL database:
   ```sql
   CREATE DATABASE shopsphere_db;
   ```
2. Set environment variables:
   ```bash
   export SPRING_PROFILES_ACTIVE=mysql
   export DB_HOST=localhost
   export DB_PORT=3306
   export DB_NAME=shopsphere_db
   export DB_USERNAME=your_username
   export DB_PASSWORD=your_password
   ```
3. Run:
   ```bash
   java -jar target/shopsphere-0.0.1-SNAPSHOT.jar
   ```

---

## 👤 Demo Accounts

The application auto-seeds demo data on first startup:

| Role | Email | Password |
|---|---|---|
| **Admin** | `admin@shopsphere.local` | `Admin@123` |
| **Seller** | `seller.electronics@shopsphere.local` | `Seller@123` |
| **Customer** | `customer.john@gmail.com` | `Customer@123` |

> Pre-loaded with 5 categories and sample products with inventory.

---

## 🧪 Testing

Run all 49 automated tests:

```bash
./mvnw test
```

| Test Suite | Tests | Coverage |
|---|---|---|
| AdminServiceTest | 5 | Account controls, product approval, sales reports |
| CartServiceTest | 5 | Cart CRUD, authorization, subtotal calculation |
| WishlistServiceTest | 4 | Add/remove, duplicate prevention, move to cart |
| CatalogServiceTest | 4 | Search & filters, active/inactive item handling |
| SellerProductServiceTest | 4 | Listing creation, duplicate SKU, cross-tenant block |
| DeliveryServiceTest | 3 | Shipment generation, status progression |
| CheckoutServiceTest | 4 | Validation, stock reservation, delivery fee rules |
| OrderServiceTest | 3 | Cancellation, stock restoration, access security |
| PaymentServiceTest | 4 | Payment success/failure, idempotency, refunds |
| ReviewServiceTest | 6 | Verified reviews, rating bounds, moderation |
| AuthenticationTests | 4 | Login by email/mobile, failure handler, lockout |
| UserServiceTest | 3 | Registration, duplicate email/mobile checks |

**Result: 49 tests passed, 0 failures, 0 skipped**

---

## 📊 Implementation Coverage

Based on the Requirements Traceability Matrix: **41 / 43 Functional Requirements implemented = 95.35%**

<details>
<summary>Coverage breakdown</summary>

- ✅ **User Management** — 5/5 FRs
- ✅ **Product & Inventory Management** — 6/6 FRs
- ✅ **Cart & Wishlist** — 3/3 FRs
- ✅ **Order Management** — 6/6 FRs
- ✅ **Payment Management** — 6/6 FRs
- ✅ **Delivery & Tracking** — 4/4 FRs
- ✅ **Review & Feedback** — 2/3 FRs
- ✅ **Administration** — 7/7 FRs
- ✅ **Seller/Vendor** — 2/3 FRs

</details>

---

## 📸 Screenshots

| Homepage | Product Catalogue | Product Detail |
|---|---|---|
| ![Homepage](screenshots/homepage.png) | ![Catalogue](screenshots/catalogue.png) | ![Product](screenshots/product-detail.png) |

| Shopping Cart | Checkout | Payment |
|---|---|---|
| ![Cart](screenshots/cart.png) | ![Checkout](screenshots/checkout.png) | ![Payment](screenshots/payment.png) |

| Customer Orders | Seller Dashboard | Admin Dashboard |
|---|---|---|
| ![Orders](screenshots/orders.png) | ![Seller](screenshots/seller-dashboard.png) | ![Admin](screenshots/admin-dashboard.png) |

> ⚠️ Add your own screenshots to a `screenshots/` folder to make these links work.

---

## 🏗️ Architecture

ShopSphere follows a **layered architecture** with clear separation of concerns:

```
┌─────────────────────────────────────────────┐
│              Thymeleaf Views                │
├─────────────────────────────────────────────┤
│          Controllers (Spring MVC)           │
├─────────────────────────────────────────────┤
│          Services (Business Logic)          │
├─────────────────────────────────────────────┤
│        Repositories (Spring Data JPA)       │
├─────────────────────────────────────────────┤
│       Database (H2 / MySQL via JDBC)        │
└─────────────────────────────────────────────┘
```

**Design Methodology:** V-Model (Verification & Validation)

---

## 📄 License

This project is developed as an academic project for the **CSE Department, Techno Main Salt Lake**.

---

## 🤝 Contributing

This is an individual academic project. Contributions are not being accepted at this time.
