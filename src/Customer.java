// =============================================================================
// Customer.java
// =============================================================================
// PURPOSE : Represents a restaurant customer.
//
// INHERITANCE : Extends User, so it automatically has firstname, lastname,
//   age, and all the getters/setters — no need to re-declare them here.
//
// The keyword "extends" means Customer IS-A User.
// "super(...)" passes the arguments up to User's constructor.
// =============================================================================

public class Customer extends User {

    // No-arg constructor — delegates to User()
    public Customer() {
        super();
    }

    // Full constructor — delegates to User(fname, lname, age)
    public Customer(String fname, String lname, int age) {
        super(fname, lname, age);
    }
}
