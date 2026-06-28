// =============================================================================
// Admin.java
// =============================================================================
// PURPOSE : Represents a restaurant staff / administrator.
//
// Structurally identical to Customer right now, but keeping it as a separate
// class lets you add admin-only methods later (e.g., deleteUser(), closeDay())
// without touching the Customer class.
// =============================================================================

public class Admin extends User {

    public Admin() {
        super();
    }

    public Admin(String fname, String lname, int age) {
        super(fname, lname, age);
    }
}
