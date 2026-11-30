/**
 * ShopSphere — Client-side Interactions
 * Milestone M0: Design system JS utilities
 */

document.addEventListener('DOMContentLoaded', function () {

    // ── Bootstrap tooltip initialisation ────────────────────────────────────
    const tooltipEls = document.querySelectorAll('[data-bs-toggle="tooltip"]');
    tooltipEls.forEach(el => new bootstrap.Tooltip(el));

    // ── Auto-dismiss alert banners after 5 s ─────────────────────────────────
    document.querySelectorAll('.alert-dismissible').forEach(function (alert) {
        setTimeout(function () {
            const bsAlert = bootstrap.Alert.getOrCreateInstance(alert);
            if (bsAlert) bsAlert.close();
        }, 5000);
    });

    // ── Navbar shadow on scroll ──────────────────────────────────────────────
    const navbar = document.querySelector('.navbar-custom');
    if (navbar) {
        const onScroll = () => {
            navbar.classList.toggle('scrolled', window.scrollY > 10);
        };
        window.addEventListener('scroll', onScroll, { passive: true });
        onScroll(); // run once on load
    }

    // ── Quantity input guard: prevent non-positive values ───────────────────
    document.querySelectorAll('input[type="number"][min]').forEach(function (input) {
        input.addEventListener('change', function () {
            const min = parseInt(this.min, 10) || 1;
            const max = parseInt(this.max, 10) || Infinity;
            const val = parseInt(this.value, 10);
            if (isNaN(val) || val < min) this.value = min;
            if (val > max) this.value = max;
        });
    });

});

/**
 * Pre-fill login form with demonstration persona credentials.
 * Called by onclick handlers on the login page persona buttons.
 *
 * @param {'customer'|'seller'|'admin'} role
 */
function fillCredentials(role) {
    const emailInput    = document.getElementById('username');
    const passwordInput = document.getElementById('password');
    if (!emailInput || !passwordInput) return;

    const personas = {
        customer: { email: 'customer.apurba@gmail.com',             password: 'Customer@123' },
        seller:   { email: 'seller.electronics@shopsphere.local',   password: 'Seller@123'   },
        admin:    { email: 'admin@shopsphere.local',                password: 'Admin@123'    }
    };

    const persona = personas[role];
    if (!persona) return;

    emailInput.value    = persona.email;
    passwordInput.value = persona.password;

    // Brief visual feedback
    emailInput.classList.add('border-primary');
    setTimeout(() => emailInput.classList.remove('border-primary'), 1200);
}
