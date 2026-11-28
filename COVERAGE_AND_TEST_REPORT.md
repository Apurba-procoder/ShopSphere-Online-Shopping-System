# ShopSphere — Implementation Coverage & Test Case Report (Milestone M5)

## 1. Implementation Coverage Calculation

Based on the Requirements Traceability Matrix (`Reference/SHOPPING_SYSTEM_TRACEABILITY_MATRIX.xlsx`), there are **43 Functional Requirements (FRs)** and **14 Non-Functional Requirements (NFRs)** (57 total requirements).

### Atomic Functional Requirements (FR) Coverage:
$$\text{Coverage} = \frac{\text{Implemented Atomic FRs}}{\text{Total Atomic FRs}} \times 100 = \frac{41}{43} \times 100 = \mathbf{95.35\%}$$

*(Minimum 50% requirement: **ACHIEVED — 95.35%**)*

### Breakdown by Status:
- **Fully Implemented & Tested FRs (41 / 43):**
  - **User Management (5/5):** `FR-UM-01` (Customer Registration), `FR-UM-02` (Authentication & Role Session), `FR-UM-03` (Profile & Address Maintenance), `FR-UM-04` (Logout & Session Expiry), `FR-UM-05` (Admin Account Controls).
  - **Product & Inventory Management (6/6):** `FR-PIM-01` (Product Discovery), `FR-PIM-02` (Product Detail & Selection), `FR-PIM-03` (Seller Creates Listing), `FR-PIM-04` (Seller Updates Own Listing), `FR-PIM-05` (Catalog Administration), `FR-PIM-06` (Inventory Maintenance).
  - **Cart & Wishlist Management (3/3):** `FR-CW-01` (Cart Maintenance), `FR-CW-02` (Cart Totals & Availability), `FR-CW-03` (Wishlist Maintenance).
  - **Order Management (6/6):** `FR-OM-01` (Validate Checkout Request), `FR-OM-02` (Create Order & Snapshot), `FR-OM-03` (Order History & Details), `FR-OM-04` (Cancellation Request), `FR-OM-05` (Return & Refund Request), `FR-OM-06` (Order Lifecycle Updates).
  - **Payment Management (6/6):** `FR-PM-01` (Initiate Payment), `FR-PM-02` (Validate Payment Request), `FR-PM-03` (Mock Gateway Outcome), `FR-PM-04` (Record Payment Transaction), `FR-PM-05` (Simulated Refund), `FR-PM-06` (Duplicate Request Protection).
  - **Delivery & Tracking (4/4):** `FR-DT-01` (Create Internal Shipment), `FR-DT-02` (Shipment & Tracking Identifiers), `FR-DT-03` (Customer Tracking View), `FR-DT-04` (Simulated Tracking Updates).
  - **Review & Feedback Management (2/3):** `FR-RF-01` (Submit Verified Review), `FR-RF-03` (Review Moderation).
  - **Administration (7/7):** `FR-ADM-01` (User Admin), `FR-ADM-02` (Catalog Admin), `FR-ADM-03` (Order Admin), `FR-ADM-04` (Inventory Admin), `FR-ADM-05` (Payment Monitoring), `FR-ADM-06` (Review Admin), `FR-ADM-07` (Basic Reports & Alerts).
  - **Seller/Vendor (2/3):** `FR-SELL-01` (Seller Data Ownership), `FR-SELL-02` (Listing Status Feedback).
- **Partially Implemented FRs (1 / 43):**
  - `FR-SELL-03` (Order-processing updates): Seller can view orders containing their items (`/seller/orders`), while shipment progression is centrally controlled by Admin (`/admin/shipments/simulator`).
- **Not Implemented FRs (1 / 43):**
  - `FR-RF-02` (Manage own review): Customers can submit verified reviews, and Admins can hide/restore them, but customer self-edit/delete of published reviews is not exposed.

---

## 2. Automated Test Case Report

Executed via `.\.mvn_tool\apache-maven-3.9.9\bin\mvn.cmd test`:
- **Total Tests Run:** 49
- **Passed:** 49
- **Failed:** 0
- **Skipped:** 0

| Test Suite | Tests | Scope & Verification Evidence |
|---|---|---|
| `AdminServiceTest` | 5 | Self-disable prevention, account status toggling, product approval/rejection with reason, sales report aggregates. |
| `CartServiceTest` | 5 | Add to cart, quantity update, remove item, unauthorized access checks, subtotal calculation. |
| `WishlistServiceTest` | 4 | Add to wishlist, duplicate prevention, remove item, move item to cart. |
| `CatalogServiceTest` | 4 | Search & filters, active item retrieval, inactive item hiding, quantity validator. |
| `SellerProductServiceTest` | 4 | Listing creation (`PENDING_APPROVAL`), duplicate SKU block, cross-tenant modification block, non-negative stock validation. |
| `DeliveryServiceTest` | 3 | Shipment generation on paid order, unpaid order rejection, sequential status progression & terminal state enforcement. |
| `CheckoutServiceTest` | 4 | Empty cart check, insufficient inventory rejection, ₹999 delivery fee rule, atomic order placement & stock reservation. |
| `OrderServiceTest` | 3 | Cancel order with stock restoration & refund trigger, cancellation state rules, customer access security. |
| `PaymentServiceTest` | 4 | Successful payment commits stock & confirms order, failed payment restores stock, idempotency key deduplication, refund execution. |
| `ReviewServiceTest` | 6 | Verified purchase review submission, 1–5 star rating bounds, undelivered order rejection, cross-customer block, duplicate prevention, admin moderation. |
| `CustomAuthenticationFailureHandlerTest` | 1 | Consecutive failure counter and account locking. |
| `CustomUserDetailsServiceTest` | 3 | Email login, mobile login, non-existent user handling. |
| `UserServiceTest` | 3 | Customer registration, duplicate email check, duplicate mobile check. |

---

## 3. Browser & Frontend Verification Summary

Verified against running Spring Boot application at `http://localhost:8080`:
- **Public Pages:** `/` (Homepage), `/catalog`, `/product/1`, `/login`, `/register/customer` — all return HTTP 200 with 0 console errors and 0 broken images.
- **Customer Flow:** Login redirects cleanly to `/`; Cart (`/customer/cart`), Checkout (`/customer/checkout`), Mock Payment Gateway (`/payment/{orderNo}`), Payment Result (`/payment/result/{txnId}`), Order History (`/customer/orders`), Order Details (`/customer/orders/{orderNo}`), and Order Tracking (`/customer/tracking/{orderNo}`) all verified HTTP 200 with visible status badges.
- **Seller Flow:** Login redirects cleanly to `/`; `/seller/dashboard` and `/seller/orders` verified HTTP 200 with full table and visible status badges.
- **Admin Flow:** Login redirects cleanly to `/`; `/admin/dashboard`, `/admin/shipments/simulator`, and `/admin/reviews` verified HTTP 200.
