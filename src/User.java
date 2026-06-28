// =============================================================================
// User.java
// =============================================================================
// PURPOSE : Abstract base class for ALL users in the system.
//
// DATA STRUCTURE USED : None directly — but this class demonstrates
//   INHERITANCE, where Customer and Admin "extend" this class and
//   automatically receive all fields and methods defined here.
//
// KEY OOP CONCEPT : "abstract" means you can never write `new User()`.
//   You must create a concrete subclass (Customer or Admin) instead.
//   This prevents creating a nameless, roleless "ghost" user.
//
// RELATIONSHIP DIAGRAM:
//
//         User  (abstract)
//        /    \
//  Customer   Admin
//
// =============================================================================

public abstract class User {

    // Private fields — only this class can read/write them directly.
    // Subclasses must use the getters/setters below.
    private String m_firstname;
    private String m_lastname;
    private int    m_age;

    // ── No-arg constructor ─────────────────────────────────────────────────────
    // Sets every field to a safe empty default.
    // Called by subclasses: super()
    public User() {
        this.m_firstname = "";
        this.m_lastname  = "";
        this.m_age       = 0;
    }

    // ── Parameterized constructor ──────────────────────────────────────────────
    // Sets all fields in one call.
    // Called by subclasses: super(fname, lname, age)
    public User(String fname, String lname, int age) {
        this.m_firstname = fname;
        this.m_lastname  = lname;
        this.m_age       = age;
    }

    // ── Setters ────────────────────────────────────────────────────────────────
    public void setFirstname(String fname) { this.m_firstname = fname; }
    public void setLastname(String lname)  { this.m_lastname  = lname; }
    public void setAge(int age)            { this.m_age       = age;   }

    // ── Getters ────────────────────────────────────────────────────────────────
    public String getFirstname() { return this.m_firstname; }
    public String getLastname()  { return this.m_lastname;  }
    public int    getAge()       { return this.m_age;       }

    // ── Helper ─────────────────────────────────────────────────────────────────
    // Returns "Firstname Lastname" — used in receipts and welcome messages.
    public String getFullName() {
        return this.m_firstname + " " + this.m_lastname;
    }
}
