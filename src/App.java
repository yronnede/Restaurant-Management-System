// =============================================================================
// App.java
// =============================================================================
// PURPOSE : Main controller — handles ALL user interaction.
//   Sits between the user (keyboard) and the data (DataManager, SearchEngine).
//
// DATA STRUCTURES USED (summary — details in each section):
//   LinkedHashMap<String, List<MenuItem>>  — the full menu, category-ordered
//   HashMap<String, Account>               — fast account lookup (via DataManager)
//   Stack<OrderItem>                       — live order session (undo support)
//   Queue<Bill>       via OrderQueue       — kitchen FIFO queue
//   Stack<Bill>       via OrderQueue       — completed orders log
//   ArrayList<MenuItem>                    — search results, sorted displays
//   PriorityQueue<MenuItem> via SearchEngine — cheapest-first search results
//
// ALGORITHMS USED:
//   Bubble Sort   — sort menu items by price (in admin view)
//   Binary Search — find item by ID after sorting
//   Linear Search — find items by partial name
//   Recursion     — calculate bill total
// =============================================================================

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Scanner;
import java.util.Stack;

public class App {

    // ── Display constants ──────────────────────────────────────────────────────
    private static final String DIVIDER   = "=".repeat(52);
    private static final String THIN_LINE = "-".repeat(52);

    // Fixed display order for menu categories (matches menu.json key order)
    private static final String[] CATEGORIES = {
        "Appetizer", "Main Course", "Pizza", "Beverage", "Dessert"
    };

    // ── Fields ─────────────────────────────────────────────────────────────────
    private Scanner     m_scanner;       // reads keyboard input
    private DataManager m_data;          // all file I/O (Gson)
    private Account     m_loggedIn;      // currently logged-in account
    private OrderQueue  m_orderQueue;    // kitchen queue (Queue + Stack inside)

    // The live menu — loaded from menu.json after login
    // LinkedHashMap preserves category order (Appetizer first, Dessert last)
    private LinkedHashMap<String, List<MenuItem>> m_menu;

    // ── Constructor ────────────────────────────────────────────────────────────
    public App() {
        this.m_scanner    = new Scanner(System.in);
        this.m_data       = new DataManager();
        this.m_orderQueue = new OrderQueue();
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  ENTRY POINT
    // ══════════════════════════════════════════════════════════════════════════

    public void run() {
        printBanner();
        authScreen();           // blocks until login or register succeeds

        m_menu = m_data.loadMenu(); // load menu fresh after login

        if (m_loggedIn.getRole() == Account.Role.ADMIN) {
            adminPanel();
        } else {
            customerSession();
        }

        System.out.println("  Goodbye, " + m_loggedIn.getFirstname() + "!\n");
        m_scanner.close();
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  AUTH SCREEN — LOGIN / REGISTER
    // ══════════════════════════════════════════════════════════════════════════

    private void authScreen() {
        while (m_loggedIn == null) {
            System.out.println("\n" + DIVIDER);
            System.out.println("  1. Login");
            System.out.println("  2. Register");
            System.out.println("  3. Exit");
            System.out.println(THIN_LINE);
            System.out.print("  Choice: ");

            switch (prompt()) {
                case "1": login();    break;
                case "2": register(); break;
                case "3": System.out.println("  Goodbye!"); System.exit(0);
                default:  System.out.println("  [!] Enter 1, 2, or 3.");
            }
        }
    }

    // ── Login ──────────────────────────────────────────────────────────────────
    // DataManager.findAccount() does a HashMap.get(username) — O(1).
    private void login() {
        System.out.println("\n  -- LOGIN --");
        System.out.print("  Username: ");
        String username = prompt();

        // HashMap lookup — instant, regardless of how many accounts exist
        Account account = m_data.findAccount(username);

        if (account == null) {
            System.out.println("  [!] Username not found.");
            return;
        }

        System.out.print("  Password: ");
        String password = prompt();

        if (!account.getPassword().equals(password)) {
            System.out.println("  [!] Incorrect password.");
            return;
        }

        m_loggedIn = account;
        System.out.printf("%n  Welcome back, %s! (%s)%n",
            account.getFirstname(), account.getRole());
    }

    // ── Register ───────────────────────────────────────────────────────────────
    // DataManager.registerAccount() puts into HashMap then saves to JSON.
    private void register() {
        System.out.println("\n  -- REGISTER --");
        System.out.print("  Username: ");
        String username = prompt();

        if (username.isEmpty()) { System.out.println("  [!] Username cannot be blank."); return; }

        // HashMap.containsKey() check — done inside DataManager.registerAccount()
        System.out.print("  Password: ");
        String password = prompt();
        if (password.isEmpty()) { System.out.println("  [!] Password cannot be blank."); return; }

        System.out.print("  First name: ");  String firstname = prompt();
        System.out.print("  Last name: ");   String lastname  = prompt();
        System.out.print("  Age: ");
        int age = 0;
        try { age = Integer.parseInt(prompt()); } catch (NumberFormatException e) { age = 0; }

        Account newAcc = new Account(username, password,
            Account.Role.CUSTOMER, firstname, lastname, age);

        boolean ok = m_data.registerAccount(newAcc);
        if (ok) {
            m_loggedIn = newAcc;
            System.out.println("  Account created! Welcome, " + firstname + "!");
        } else {
            System.out.println("  [!] Username already taken.");
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  CUSTOMER SESSION
    // ══════════════════════════════════════════════════════════════════════════
    //
    // DATA STRUCTURE SPOTLIGHT : Stack<OrderItem>
    // ─────────────────────────────────────────────
    // During ordering, the customer's chosen items are kept in a Stack.
    //
    // Why Stack?
    //   Stack is LIFO (Last In, First Out).
    //   When the customer says "undo last item", we call stack.pop() which
    //   removes the most recent item — exactly what undo means.
    //
    // At checkout, we drain the Stack into an ArrayList for the Bill,
    // because Bill uses ArrayList for ordered display on the receipt.
    //
    // Stack operations used:
    //   push(item)  — add item to top
    //   pop()       — remove and return top item (throws if empty)
    //   peek()      — look at top item without removing
    //   isEmpty()   — check if nothing ordered yet

    private void customerSession() {
        Customer customer = m_loggedIn.toCustomer();

        // The live order: Stack<OrderItem>
        // Every item the customer adds goes onto this stack
        Stack<OrderItem> orderStack = new Stack<>();

        boolean ordering = true;
        while (ordering) {
            printCustomerMenu();
            System.out.print("  Choice: ");

            switch (prompt()) {
                case "1": browseAndOrder(orderStack); break;
                case "2": searchAndOrder(orderStack); break;
                case "3": viewCurrentOrder(orderStack); break;
                case "4": undoLastItem(orderStack); break;
                case "5": ordering = checkout(customer, orderStack); break;
                case "6": ordering = false; break;
                default:  System.out.println("  [!] Enter 1-6.");
            }
        }
    }

    private void printCustomerMenu() {
        System.out.println("\n" + DIVIDER);
        System.out.println("        MANGKOY RESTAURANT - ORDER MENU");
        System.out.println(THIN_LINE);
        System.out.println("  1. Browse Menu by Category");
        System.out.println("  2. Search Item by Name");
        System.out.println("  3. View Current Order");
        System.out.println("  4. Undo Last Item Added");
        System.out.println("  5. Checkout");
        System.out.println("  6. Exit");
        System.out.println(DIVIDER);
    }

    // ── Browse by category and add to Stack ───────────────────────────────────
    // LinkedHashMap.keySet() gives categories in insertion order.
    // We use CATEGORIES[] to display them numbered.
    private void browseAndOrder(Stack<OrderItem> orderStack) {
        System.out.println("\n  -- SELECT CATEGORY --");
        for (int i = 0; i < CATEGORIES.length; i++) {
            System.out.printf("  %d. %s%n", i + 1, CATEGORIES[i]);
        }
        System.out.println("  0. Back");
        System.out.print("  Choice: ");

        int choice = toInt(prompt());
        if (choice < 1 || choice > CATEGORIES.length) return;

        String category = CATEGORIES[choice - 1];
        List<MenuItem> items = m_menu.getOrDefault(category, new ArrayList<>());

        if (items.isEmpty()) {
            System.out.println("  (No items in this category.)");
            return;
        }

        // Display the category items
        System.out.println("\n  -- " + category.toUpperCase() + " --");
        for (MenuItem item : items) {
            System.out.println("  " + item);
        }
        System.out.println("  0. Back");
        System.out.print("\n  Enter item ID to order: ");

        int itemID = toInt(prompt());
        if (itemID == 0) return;

        // Use BINARY SEARCH to find the item after sorting by ID
        // We first sort by price (bubbleSort) then re-sort by ID for binary search
        // For simplicity here we use linear scan since IDs aren't necessarily sorted
        MenuItem selected = findItemByID(items, itemID);

        if (selected == null) {
            System.out.println("  [!] Item not found.");
            return;
        }
        if (!selected.isAvailable()) {
            System.out.println("  [!] " + selected.getItemName() + " is unavailable.");
            return;
        }

        System.out.print("  Quantity: ");
        int qty = toInt(prompt());
        if (qty <= 0) { System.out.println("  [!] Quantity must be at least 1."); return; }

        // Push new OrderItem onto the Stack — O(1) operation
        OrderItem orderItem = new OrderItem(
            orderStack.size() + 1,   // line number on receipt
            selected,
            qty,
            selected.getPrice()
        );
        orderStack.push(orderItem);

        System.out.printf("  Added: %dx %s @ P%.2f%n",
            qty, selected.getItemName(), selected.getPrice());
        System.out.printf("  Running total: P%.2f (before VAT)%n",
            calcStackTotal(orderStack));
    }

    // ── ALGORITHM : Linear Search by name ─────────────────────────────────────
    // SearchEngine.linearSearchByName() scans all items across all categories.
    // Results are sorted cheapest-first by PriorityQueue inside SearchEngine.
    private void searchAndOrder(Stack<OrderItem> orderStack) {
        System.out.print("\n  Search item name: ");
        String keyword = prompt();

        if (keyword.isEmpty()) { System.out.println("  [!] Enter a keyword."); return; }

        // Flatten all categories into one list for cross-category search
        List<MenuItem> allItems = m_data.getAllMenuItems();

        // Linear search — checks every item for a name match
        List<MenuItem> results = SearchEngine.linearSearchByName(allItems, keyword);

        if (results.isEmpty()) {
            System.out.println("  No items found for: " + keyword);
            return;
        }

        System.out.println("\n  -- SEARCH RESULTS (sorted cheapest first) --");
        for (MenuItem item : results) {
            System.out.println("  " + item);
        }
        System.out.println("  0. Back");
        System.out.print("\n  Enter item ID to order: ");

        int itemID = toInt(prompt());
        if (itemID == 0) return;

        MenuItem selected = findItemByID(results, itemID);
        if (selected == null) { System.out.println("  [!] Item not found."); return; }
        if (!selected.isAvailable()) { System.out.println("  [!] Unavailable."); return; }

        System.out.print("  Quantity: ");
        int qty = toInt(prompt());
        if (qty <= 0) { System.out.println("  [!] Must be at least 1."); return; }

        OrderItem orderItem = new OrderItem(
            orderStack.size() + 1, selected, qty, selected.getPrice());
        orderStack.push(orderItem);

        System.out.printf("  Added: %dx %s @ P%.2f%n",
            qty, selected.getItemName(), selected.getPrice());
    }

    // ── View current order (Stack contents) ────────────────────────────────────
    // We iterate the Stack bottom-to-top for display (index 0 = bottom = first added)
    private void viewCurrentOrder(Stack<OrderItem> orderStack) {
        if (orderStack.isEmpty()) {
            System.out.println("\n  (Your order is empty.)");
            return;
        }
        System.out.println("\n  -- YOUR CURRENT ORDER --");
        // Stack iteration: index 0 is the bottom (oldest), last index is top (newest)
        for (int i = 0; i < orderStack.size(); i++) {
            System.out.println(orderStack.get(i));
        }
        System.out.println(THIN_LINE);

        // Recursive total via Bill (demo of recursion algorithm)
        Bill tempBill = new Bill(0, null);
        for (OrderItem oi : orderStack) tempBill.addOrderItem(oi);
        System.out.printf("  Sub-total (before VAT): P%.2f%n", tempBill.getSubTotal());
        System.out.printf("  VAT (12%%):              P%.2f%n", tempBill.getVatAmount());
        System.out.printf("  Total:                  P%.2f%n", tempBill.getTotalAmount());
    }

    // ── UNDO : pop last item from Stack ───────────────────────────────────────
    // Stack.pop() removes the MOST RECENTLY ADDED item — perfect for undo.
    private void undoLastItem(Stack<OrderItem> orderStack) {
        if (orderStack.isEmpty()) {
            System.out.println("\n  (Nothing to undo — order is empty.)");
            return;
        }
        // pop() removes and returns the top (last added) item
        OrderItem removed = orderStack.pop();
        System.out.printf("  Removed: %dx %s%n",
            removed.getQuantity(), removed.getMenuItem().getItemName());
    }

    // ── Checkout ───────────────────────────────────────────────────────────────
    // Converts Stack<OrderItem> → Bill → sends to OrderQueue (FIFO kitchen queue)
    private boolean checkout(Customer customer, Stack<OrderItem> orderStack) {
        if (orderStack.isEmpty()) {
            System.out.print("\n  Order is empty. Exit? (y/n): ");
            return prompt().equalsIgnoreCase("y"); // true = exit session
        }

        // Build the Bill from the Stack contents
        int billID = m_orderQueue.pendingCount() + m_orderQueue.completedCount() + 1;
        Bill bill = new Bill(billID, customer);

        // Drain the Stack into the Bill (bottom-to-top = order items were added)
        for (int i = 0; i < orderStack.size(); i++) {
            bill.addOrderItem(orderStack.get(i));
        }

        // Print the receipt (uses recursive total inside Bill)
        bill.printReceipt();

        // Add bill to kitchen queue (Queue.offer() = enqueue at tail)
        int orderNum = m_orderQueue.enqueueOrder(bill);
        System.out.printf("  Order #%d sent to kitchen!%n", orderNum);
        m_orderQueue.printQueueStatus();

        return false; // false = exit ordering loop
    }

    // ── Helper: sum stack total without a Bill (for running total display) ─────
    private double calcStackTotal(Stack<OrderItem> stack) {
        double total = 0;
        for (OrderItem oi : stack) total += oi.getSubTotal();
        return total;
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  ADMIN PANEL
    // ══════════════════════════════════════════════════════════════════════════

    private void adminPanel() {
        System.out.println("\n  Welcome, Admin " + m_loggedIn.getFirstname() + "!");
        boolean active = true;
        while (active) {
            System.out.println("\n" + DIVIDER);
            System.out.println("              ADMIN PANEL");
            System.out.println(THIN_LINE);
            System.out.println("  1. View Full Menu");
            System.out.println("  2. View Menu Sorted by Price (Bubble Sort)");
            System.out.println("  3. Search Item by ID (Binary Search)");
            System.out.println("  4. Search Item by Name (Linear Search)");
            System.out.println("  5. Add Menu Item");
            System.out.println("  6. Remove Menu Item");
            System.out.println("  7. Toggle Item Availability");
            System.out.println("  8. View Kitchen Queue");
            System.out.println("  9. Process Next Kitchen Order");
            System.out.println(" 10. View All Accounts");
            System.out.println(" 11. Exit");
            System.out.println(DIVIDER);
            System.out.print("  Choice: ");

            switch (prompt()) {
                case "1":  adminViewMenu(false);         break;
                case "2":  adminViewMenuSorted();        break;
                case "3":  adminBinarySearchByID();      break;
                case "4":  adminLinearSearchByName();    break;
                case "5":  adminAddItem();               break;
                case "6":  adminRemoveItem();            break;
                case "7":  adminToggleAvailability();    break;
                case "8":  m_orderQueue.printQueueStatus(); break;
                case "9":  adminProcessOrder();          break;
                case "10": adminViewAccounts();          break;
                case "11": active = false;               break;
                default:   System.out.println("  [!] Enter 1-11.");
            }
        }
    }

    // ── 1. View full menu ──────────────────────────────────────────────────────
    // Iterates LinkedHashMap in category order.
    private void adminViewMenu(boolean showUnavailable) {
        System.out.println("\n" + DIVIDER);
        System.out.println("                FULL MENU");
        System.out.println(DIVIDER);

        for (String cat : CATEGORIES) {
            List<MenuItem> items = m_menu.getOrDefault(cat, new ArrayList<>());
            System.out.println("\n  [ " + cat + " ]");
            if (items.isEmpty()) { System.out.println("    (empty)"); continue; }

            for (MenuItem item : items) {
                System.out.println("  " + item);
            }
        }
    }

    // ── 2. View menu sorted by price (Bubble Sort) ─────────────────────────────
    //
    // ALGORITHM : Bubble Sort
    // ─────────────────────────────────────────────────────────────────────────
    // SearchEngine.bubbleSort() returns a sorted COPY of all items by price.
    // The original m_menu LinkedHashMap is NOT modified.
    //
    // This shows the admin "what is the cheapest item across all categories?"
    private void adminViewMenuSorted() {
        List<MenuItem> allItems = m_data.getAllMenuItems();

        // bubbleSort returns a new list — the original category lists unchanged
        List<MenuItem> sorted = SearchEngine.bubbleSort(allItems);

        System.out.println("\n" + DIVIDER);
        System.out.println("       ALL ITEMS - SORTED BY PRICE (CHEAPEST FIRST)");
        System.out.println("       Algorithm used: BUBBLE SORT");
        System.out.println(DIVIDER);

        for (int i = 0; i < sorted.size(); i++) {
            System.out.printf("  %2d. %s%n", i + 1, sorted.get(i));
        }
    }

    // ── 3. Binary Search by ID ─────────────────────────────────────────────────
    //
    // ALGORITHM : Binary Search
    // ─────────────────────────────────────────────────────────────────────────
    // Binary search only works on a SORTED list.
    // Step 1: Sort all items by menuID using bubbleSort (price comparator doesn't
    //         work here, so we do a separate sort by ID).
    // Step 2: Run binary search on the sorted list.
    //
    // For demo clarity we do an inline bubble sort by ID here.
    private void adminBinarySearchByID() {
        System.out.print("\n  Enter Menu Item ID to find: ");
        int targetID = toInt(prompt());

        // Get all items and sort by menuID (not price) using a simple bubble sort
        List<MenuItem> allItems = m_data.getAllMenuItems();

        // Bubble sort by ID — same algorithm, different comparison
        List<MenuItem> sortedByID = new ArrayList<>(allItems);
        int n = sortedByID.size();
        for (int pass = 0; pass < n - 1; pass++) {
            for (int i = 0; i < n - 1 - pass; i++) {
                if (sortedByID.get(i).getMenuID() > sortedByID.get(i + 1).getMenuID()) {
                    MenuItem temp = sortedByID.get(i);
                    sortedByID.set(i, sortedByID.get(i + 1));
                    sortedByID.set(i + 1, temp);
                }
            }
        }

        // Now run binary search on the sorted-by-ID list
        MenuItem found = SearchEngine.binarySearchByID(sortedByID, targetID);

        System.out.println("\n  Algorithm used: BINARY SEARCH (on ID-sorted list)");
        if (found != null) {
            System.out.println("  Found: " + found);
        } else {
            System.out.println("  No item found with ID: " + targetID);
        }
    }

    // ── 4. Linear Search by name ───────────────────────────────────────────────
    //
    // ALGORITHM : Linear Search
    // ─────────────────────────────────────────────────────────────────────────
    // Scans every item in every category, matching by partial name.
    // Results returned sorted cheapest-first via PriorityQueue inside SearchEngine.
    private void adminLinearSearchByName() {
        System.out.print("\n  Search keyword: ");
        String keyword = prompt();

        List<MenuItem> results = SearchEngine.linearSearchByName(
            m_data.getAllMenuItems(), keyword);

        System.out.println("\n  Algorithm used: LINEAR SEARCH + PRIORITY QUEUE sort");
        if (results.isEmpty()) {
            System.out.println("  No items matched: " + keyword);
        } else {
            System.out.printf("  Found %d item(s) — sorted cheapest first:%n", results.size());
            for (MenuItem item : results) {
                System.out.println("  " + item);
            }
        }
    }

    // ── 5. Add menu item ───────────────────────────────────────────────────────
    private void adminAddItem() {
        System.out.println("\n  -- ADD MENU ITEM --");
        System.out.println("  Categories: ");
        for (int i = 0; i < CATEGORIES.length; i++) {
            System.out.printf("    %d. %s%n", i + 1, CATEGORIES[i]);
        }
        System.out.print("  Choose category (1-5): ");
        int catIdx = toInt(prompt()) - 1;
        if (catIdx < 0 || catIdx >= CATEGORIES.length) {
            System.out.println("  [!] Invalid category."); return;
        }
        String category = CATEGORIES[catIdx];

        System.out.print("  Item name: ");        String name = prompt();
        System.out.print("  Description: ");      String desc = prompt();
        System.out.print("  Price: ");
        double price;
        try { price = Double.parseDouble(prompt()); }
        catch (NumberFormatException e) { System.out.println("  [!] Invalid price."); return; }

        int newID = m_data.getMaxMenuID() + 1; // always unique

        MenuItem newItem = new MenuItem(newID, name, desc, price, category, true);

        // Add to in-memory LinkedHashMap
        m_menu.computeIfAbsent(category, k -> new ArrayList<>()).add(newItem);

        // Persist to menu.json
        m_data.saveMenu(m_menu);
        System.out.printf("  Added [ID:%d] %s to %s (P%.2f)%n", newID, name, category, price);
    }

    // ── 6. Remove menu item ────────────────────────────────────────────────────
    private void adminRemoveItem() {
        adminViewMenu(true);
        System.out.print("\n  Enter item ID to remove (0 to cancel): ");
        int id = toInt(prompt());
        if (id == 0) return;

        boolean removed = false;
        for (List<MenuItem> items : m_menu.values()) {
            // removeIf: removes the element where menuID matches — O(n)
            removed = items.removeIf(item -> item.getMenuID() == id);
            if (removed) break;
        }

        if (removed) {
            m_data.saveMenu(m_menu);
            System.out.println("  Item #" + id + " removed.");
        } else {
            System.out.println("  [!] Item #" + id + " not found.");
        }
    }

    // ── 7. Toggle availability ─────────────────────────────────────────────────
    private void adminToggleAvailability() {
        adminViewMenu(true);
        System.out.print("\n  Enter item ID to toggle (0 to cancel): ");
        int id = toInt(prompt());
        if (id == 0) return;

        for (List<MenuItem> items : m_menu.values()) {
            for (MenuItem item : items) {
                if (item.getMenuID() == id) {
                    item.setAvailability(!item.isAvailable());
                    m_data.saveMenu(m_menu);
                    System.out.printf("  %s is now %s.%n",
                        item.getItemName(),
                        item.isAvailable() ? "AVAILABLE" : "UNAVAILABLE");
                    return;
                }
            }
        }
        System.out.println("  [!] Item #" + id + " not found.");
    }

    // ── 9. Process next kitchen order (dequeue) ────────────────────────────────
    // OrderQueue.dequeueOrder() calls Queue.poll() — removes from front (FIFO)
    // and pushes to the completed Stack.
    private void adminProcessOrder() {
        if (!m_orderQueue.hasPendingOrders()) {
            System.out.println("\n  No pending orders in queue.");
            return;
        }
        Bill served = m_orderQueue.dequeueOrder(); // poll() from Queue front
        System.out.println("\n  Served order:");
        served.printReceipt();
        m_orderQueue.printQueueStatus();
    }

    // ── 10. View all accounts ──────────────────────────────────────────────────
    // DataManager.getAllAccounts() returns HashMap values as a List.
    private void adminViewAccounts() {
        List<Account> accounts = m_data.getAllAccounts();
        System.out.println("\n" + DIVIDER);
        System.out.printf("  %-15s %-10s %-10s %-20s%n",
            "Username", "Role", "Password", "Full Name");
        System.out.println(THIN_LINE);
        for (Account acc : accounts) {
            String maskedPw = acc.getPassword().charAt(0) + "****";
            System.out.printf("  %-15s %-10s %-10s %s %s%n",
                acc.getUsername(), acc.getRole(), maskedPw,
                acc.getFirstname(), acc.getLastname());
        }
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  SHARED HELPERS
    // ══════════════════════════════════════════════════════════════════════════

    // Linear search within a specific list by menuID
    private MenuItem findItemByID(List<MenuItem> items, int id) {
        for (MenuItem item : items) {
            if (item.getMenuID() == id) return item;
        }
        return null;
    }

    // Read one line of input, trimmed
    private String prompt() {
        return m_scanner.nextLine().trim();
    }

    // Parse int safely — returns 0 on invalid input
    private int toInt(String s) {
        try { return Integer.parseInt(s); }
        catch (NumberFormatException e) { return 0; }
    }

    // ASCII banner
    private void printBanner() {
        System.out.println("\n" + DIVIDER);
        System.out.println("     MANGKOY RESTAURANT MANAGEMENT SYSTEM");
        System.out.println("         Java Data Structures Edition");
        System.out.println(THIN_LINE);
        System.out.println("  Data Structures:  ArrayList, LinkedHashMap, HashMap,");
        System.out.println("                    Stack, Queue, PriorityQueue");
        System.out.println("  Algorithms:       Bubble Sort, Binary Search,");
        System.out.println("                    Linear Search, Recursion");
        System.out.println("  Storage:          Gson JSON (accounts + menu)");
        System.out.println(DIVIDER);
    }
}
