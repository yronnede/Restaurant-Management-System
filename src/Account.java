// =============================================================================
// Account.java
// =============================================================================
// PURPOSE : The SAVED form of a user — what gets written to accounts.json.
//
// DATA STRUCTURE USED : This is a plain data class (POJO), but it is the
//   "value" stored in the HashMap<String, Account> inside DataManager.
//   HashMap key = username (String), value = Account object.
//   This gives O(1) average-case lookup: "find account by username instantly."
//
// WHY SEPARATE FROM User?
//   User/Customer/Admin are runtime objects (used while ordering).
//   Account is the persistent form (saved to disk). It adds login fields
//   (username, password, role) that don't belong on a User.
//
// GSON NOTES:
//   Gson maps JSON keys to Java field names automatically.
//   The Role enum is serialized as its name string: ADMIN or CUSTOMER.
// =============================================================================

public class Account {

    // ── Role Enum ──────────────────────────────────────────────────────────────
    // An enum is a fixed set of named constants.
    // Using enum instead of String prevents typos like "admin" vs "ADMIN".
    // Gson writes this as the string "ADMIN" or "CUSTOMER" in the JSON file.
    public enum Role { ADMIN, CUSTOMER }

    // ── Fields ─────────────────────────────────────────────────────────────────
    private String username;   // unique login name
    private String password;   // plain-text (ok for learning projects)
    private Role   role;       // ADMIN or CUSTOMER
    private String firstname;
    private String lastname;
    private int    age;

    // No-arg constructor — required by Gson before it fills in the fields
    public Account() {}

    // Full constructor — used when registering a new account
    public Account(String username, String password, Role role,
                   String firstname, String lastname, int age) {
        this.username  = username;
        this.password  = password;
        this.role      = role;
        this.firstname = firstname;
        this.lastname  = lastname;
        this.age       = age;
    }

    // ── Getters ────────────────────────────────────────────────────────────────
    public String getUsername()  { return username;  }
    public String getPassword()  { return password;  }
    public Role   getRole()      { return role;      }
    public String getFirstname() { return firstname; }
    public String getLastname()  { return lastname;  }
    public int    getAge()       { return age;       }

    // ── Setters ────────────────────────────────────────────────────────────────
    public void setUsername(String u)  { this.username  = u; }
    public void setPassword(String p)  { this.password  = p; }
    public void setRole(Role r)        { this.role      = r; }
    public void setFirstname(String f) { this.firstname = f; }
    public void setLastname(String l)  { this.lastname  = l; }
    public void setAge(int a)          { this.age       = a; }

    // ── Converters ─────────────────────────────────────────────────────────────
    // Turns this saved Account into a live runtime Customer object.
    public Customer toCustomer() { return new Customer(firstname, lastname, age); }

    // Turns this saved Account into a live runtime Admin object.
    public Admin toAdmin() { return new Admin(firstname, lastname, age); }

    @Override
    public String toString() {
        return String.format("[%-12s] %-10s | %s %s (age %d)",
            username, role, firstname, lastname, age);
    }
}
