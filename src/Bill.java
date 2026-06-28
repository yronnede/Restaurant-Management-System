// =============================================================================
// Bill.java
// =============================================================================
// PURPOSE : A customer's complete order — collects OrderItems, computes totals,
//   and prints a formatted receipt.
//
// DATA STRUCTURES USED :
//   1. ArrayList<OrderItem> — the ordered list of items on this bill.
//      Why ArrayList? The customer adds items one by one, and we need to
//      iterate over them in order when printing the receipt.
//
// ALGORITHM USED : Recursive total calculation (calculateTotalRecursive).
//   Instead of a loop, the method calls itself with a smaller list each time.
//   This is a classic "divide and conquer" pattern easy to see for beginners.
//
// VAT : Philippine VAT rate is 12%.
//   Formula: subTotal = sum of all subtotals
//            vatAmount = subTotal * 0.12
//            total = subTotal + vatAmount
//
// RELATIONSHIP:
//   Bill HAS-A Customer (who placed the order)
//   Bill HAS-MANY OrderItem (what was ordered)
// =============================================================================

import java.util.ArrayList;
import java.util.List;

public class Bill {

    private static final double VAT_RATE  = 0.12;
    private static final String DIVIDER   = "=".repeat(52);
    private static final String THIN_LINE = "-".repeat(52);

    private int              m_billID;
    private Customer         m_customer;
    private List<OrderItem>  m_orderItems;  // ArrayList — ordered, dynamic size

    // Constructor
    public Bill(int billID, Customer customer) {
        this.m_billID     = billID;
        this.m_customer   = customer;
        this.m_orderItems = new ArrayList<>();
    }

    // ── Getters ────────────────────────────────────────────────────────────────
    public int             getBillID()     { return m_billID;     }
    public Customer        getCustomer()   { return m_customer;   }
    public List<OrderItem> getOrderItems() { return m_orderItems; }

    // ── Add / Remove items ─────────────────────────────────────────────────────
    public void addOrderItem(OrderItem item) {
        m_orderItems.add(item);
    }

    // Removes the last item added (supports the Stack "undo" feature in App)
    public void removeLastItem() {
        if (!m_orderItems.isEmpty()) {
            m_orderItems.remove(m_orderItems.size() - 1);
        }
    }

    public boolean isEmpty() {
        return m_orderItems.isEmpty();
    }

    public int itemCount() {
        return m_orderItems.size();
    }

    // ── ALGORITHM : Recursive total calculation ────────────────────────────────
    //
    // HOW RECURSION WORKS (step by step):
    //
    //   Imagine the list has 3 items: [A=100, B=200, C=50]
    //
    //   Call 1: index=0 → 100 + calculateTotalRecursive(list, 1)
    //   Call 2: index=1 → 200 + calculateTotalRecursive(list, 2)
    //   Call 3: index=2 →  50 + calculateTotalRecursive(list, 3)
    //   Call 4: index=3 → BASE CASE: index == list.size() → return 0
    //
    //   Unwinding back up:
    //   Call 3 returns: 50 + 0   = 50
    //   Call 2 returns: 200 + 50 = 250
    //   Call 1 returns: 100 + 250 = 350   ← final answer
    //
    // "index" is the current position in the list.
    // When index reaches the end (list.size()), there are no more items → return 0.

    public double calculateTotalRecursive(List<OrderItem> items, int index) {
        // Base case: we have gone past the last item — nothing left to add
        if (index == items.size()) {
            return 0.0;
        }

        // Recursive case: add THIS item's subtotal + the total of all REMAINING items
        double thisItemSubTotal   = items.get(index).getSubTotal();
        double remainingItemsTotal = calculateTotalRecursive(items, index + 1);

        return thisItemSubTotal + remainingItemsTotal;
    }

    // Convenience wrapper — starts the recursion from index 0
    public double getSubTotal() {
        return calculateTotalRecursive(m_orderItems, 0);
    }

    public double getVatAmount()   { return getSubTotal() * VAT_RATE; }
    public double getTotalAmount() { return getSubTotal() + getVatAmount(); }

    // ── Print receipt ──────────────────────────────────────────────────────────
    public void printReceipt() {
        String customerName = (m_customer != null)
            ? m_customer.getFullName() : "Walk-in Customer";

        System.out.println("\n" + DIVIDER);
        System.out.println("        MANGKOY RESTAURANT - RECEIPT");
        System.out.printf ("                  Bill #%03d%n", m_billID);
        System.out.println(DIVIDER);
        System.out.printf ("  Customer : %s%n", customerName);
        System.out.println(THIN_LINE);

        for (OrderItem item : m_orderItems) {
            System.out.println(item);
        }

        System.out.println(THIN_LINE);
        System.out.printf("  Sub-total  : %33.2f%n", getSubTotal());
        System.out.printf("  VAT (12%%) : %33.2f%n", getVatAmount());
        System.out.println(THIN_LINE);
        System.out.printf("  TOTAL DUE  : %33.2f%n", getTotalAmount());
        System.out.println(DIVIDER);
        System.out.println("       Thank you for dining with us!");
        System.out.println(DIVIDER + "\n");
    }
}
