// =============================================================================
// MenuItem.java
// =============================================================================
// PURPOSE : One item on the restaurant's menu (e.g., "Garlic Bread", P85).
//
// DATA STRUCTURE USED : This class is the element stored inside:
//   - ArrayList<MenuItem>  (one list per category in the menu)
//   - PriorityQueue<MenuItem>  (used in search results sorted by price)
//
// IMPLEMENTS Comparable<MenuItem>:
//   This lets Java compare two MenuItems by price.
//   Required by PriorityQueue to know which item has lower price.
//   compareTo() returns:
//     negative  → this item is "less than" (cheaper than) the other
//     zero      → same price
//     positive  → this item is "greater than" (more expensive than) the other
//
// GSON NOTES:
//   @SerializedName("key") maps a Java field to its JSON key.
//   Our Java fields use the m_ prefix (m_menuID) but JSON uses clean names
//   (menuID). The annotation bridges that gap.
// =============================================================================

import com.google.gson.annotations.SerializedName;

public class MenuItem implements Comparable<MenuItem> {

    @SerializedName("menuID")      private int     m_menuID;
    @SerializedName("itemName")    private String  m_itemName;
    @SerializedName("description") private String  m_description;
    @SerializedName("price")       private double  m_price;
    @SerializedName("category")    private String  m_category;
    @SerializedName("available")   private boolean m_available;

    // No-arg constructor — required by Gson
    public MenuItem() {
        this.m_menuID      = 0;
        this.m_itemName    = "";
        this.m_description = "";
        this.m_price       = 0.0;
        this.m_category    = "";
        this.m_available   = false;
    }

    // Full constructor — used in code when all data is known upfront
    public MenuItem(int menuID, String itemName, String description,
                    double price, String category, boolean available) {
        this.m_menuID      = menuID;
        this.m_itemName    = itemName;
        this.m_description = description;
        this.m_price       = price;
        this.m_category    = category;
        this.m_available   = available;
    }

    // ── Setters ────────────────────────────────────────────────────────────────
    public void setMenuID(int id)            { this.m_menuID      = id;    }
    public void setItemName(String name)     { this.m_itemName    = name;  }
    public void setDescription(String desc)  { this.m_description = desc;  }
    public void setPrice(double price)       { this.m_price       = price; }
    public void setCategory(String cat)      { this.m_category    = cat;   }
    public void setAvailability(boolean val) { this.m_available   = val;   }

    // ── Getters ────────────────────────────────────────────────────────────────
    public int     getMenuID()      { return m_menuID;      }
    public String  getItemName()    { return m_itemName;    }
    public String  getDescription() { return m_description; }
    public double  getPrice()       { return m_price;       }
    public String  getCategory()    { return m_category;    }
    public boolean isAvailable()    { return m_available;   }

    // ── Comparable implementation ──────────────────────────────────────────────
    // Compares MenuItems by price so PriorityQueue can order them cheapest first.
    // Double.compare() handles floating-point comparison safely (avoids rounding bugs).
    @Override
    public int compareTo(MenuItem other) {
        return Double.compare(this.m_price, other.m_price);
    }

    // ── Display ────────────────────────────────────────────────────────────────
    // Formatted row used when printing the menu on screen.
    // Example:  [1] Garlic Bread           P85.00   - Toasted bread with garlic butter
    @Override
    public String toString() {
        String status = m_available ? "" : " [UNAVAILABLE]";
        return String.format("[%2d] %-22s P%-8.2f - %s%s",
            m_menuID, m_itemName, m_price, m_description, status);
    }
}
