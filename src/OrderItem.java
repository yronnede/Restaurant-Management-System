// =============================================================================
// OrderItem.java
// =============================================================================
// PURPOSE : One line on a customer's order — a MenuItem + quantity chosen.
//
// DATA STRUCTURE USED : OrderItem objects are stored in a Stack<OrderItem>
//   inside the ordering session.
//   Stack = last-in, first-out (LIFO). This lets the customer "undo"
//   (remove) the last item they added, like an Edit > Undo in a text editor.
//
// RELATIONSHIP : OrderItem HAS-A MenuItem (composition).
//   The MenuItem reference is the item; quantity says how many.
//
// RECEIPT ROW EXAMPLE:
//   Garlic Bread            x2   P85.00   = P170.00
// =============================================================================

public class OrderItem {

    private int      m_lineNumber;  // display number on the receipt (1, 2, 3...)
    private MenuItem m_menuItem;    // the item that was ordered
    private int      m_quantity;    // how many of this item
    private double   m_unitPrice;   // price snapshot at time of order

    // No-arg constructor
    public OrderItem() {
        this.m_lineNumber = 0;
        this.m_menuItem   = null;
        this.m_quantity   = 0;
        this.m_unitPrice  = 0.0;
    }

    // Full constructor
    // unitPrice is snapshotted here so price changes don't affect existing orders
    public OrderItem(int lineNumber, MenuItem menuItem, int quantity, double unitPrice) {
        this.m_lineNumber = lineNumber;
        this.m_menuItem   = menuItem;
        this.m_quantity   = quantity;
        this.m_unitPrice  = unitPrice;
    }

    // ── Getters ────────────────────────────────────────────────────────────────
    public int      getLineNumber() { return m_lineNumber; }
    public MenuItem getMenuItem()   { return m_menuItem;   }
    public int      getQuantity()   { return m_quantity;   }
    public double   getUnitPrice()  { return m_unitPrice;  }

    // Subtotal = quantity * unitPrice
    // Calculated on the fly — no need to store a separate field
    public double getSubTotal() {
        return m_quantity * m_unitPrice;
    }

    // Formatted receipt line
    @Override
    public String toString() {
        String name = (m_menuItem != null) ? m_menuItem.getItemName() : "Unknown";
        return String.format("  %2d. %-22s x%-3d P%-8.2f = P%.2f",
            m_lineNumber, name, m_quantity, m_unitPrice, getSubTotal());
    }
}
