// =============================================================================
// DataManager.java
// =============================================================================
// PURPOSE : Handles ALL file reading and writing.
//   Every class that needs to load or save data calls a method here.
//   App.java never touches Gson or file paths directly.
//
// DATA STRUCTURES USED:
//
//   HashMap<String, Account>
//   ──────────────────────────────────────────────────────────────────────────
//   Accounts are stored in a HashMap where key = username (String).
//   Why HashMap?
//     - O(1) average lookup: "does this username exist?" is instant.
//     - A List would need O(n) linear scan every time.
//   The accounts.json file stores a List (JSON array), but we load it into
//   a HashMap internally so all username lookups are fast.
//
//   LinkedHashMap<String, List<MenuItem>>
//   ──────────────────────────────────────────────────────────────────────────
//   The menu is stored as a map where key = category name ("Appetizer", etc.)
//   and value = list of MenuItems in that category.
//   Why LinkedHashMap (not regular HashMap)?
//     LinkedHashMap remembers the ORDER in which keys were inserted.
//     Regular HashMap does not guarantee order — categories could appear
//     randomly each time you print the menu.
//
// HOW GSON WORKS (quick reference):
//   gson.toJson(object)        → converts Java object to JSON string
//   gson.fromJson(reader, type) → reads JSON and converts to Java object
//   TypeToken<T>               → captures generic types like List<Account>
//     (needed because Java erases generic type info at runtime)
// =============================================================================

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class DataManager {

    // File paths — change only these two lines to move the data files
    private static final String ACCOUNTS_FILE = "data/accounts.json";
    private static final String MENU_FILE     = "data/menu.json";

    // Gson instance with pretty printing (indented, readable JSON output)
    private final Gson m_gson;

    public DataManager() {
        this.m_gson = new GsonBuilder()
            .setPrettyPrinting() // write indented JSON
            .create();
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  ACCOUNT PERSISTENCE
    // ══════════════════════════════════════════════════════════════════════════

    // ── Load all accounts from JSON → HashMap ──────────────────────────────────
    //
    // Step-by-step:
    //   1. Open accounts.json with FileReader
    //   2. TypeToken tells Gson the target type is List<Account>
    //   3. Gson parses each JSON object into an Account
    //   4. We then build a HashMap for O(1) username lookups
    //
    // HashMap.put(key, value) stores each account with its username as the key.
    // HashMap.get(key) later retrieves it in O(1) time.

    public HashMap<String, Account> loadAccounts() {
        File file = new File(ACCOUNTS_FILE);
        HashMap<String, Account> accountMap = new HashMap<>();

        if (!file.exists()) return accountMap; // empty map if first run

        try (FileReader reader = new FileReader(file)) {
            // TypeToken is required for generic types — List<Account>.class doesn't compile
            Type listType = new TypeToken<List<Account>>() {}.getType();
            List<Account> accountList = m_gson.fromJson(reader, listType);

            if (accountList == null) return accountMap;

            // Build the HashMap: username → Account
            for (Account acc : accountList) {
                accountMap.put(acc.getUsername().toLowerCase(), acc);
            }

        } catch (IOException e) {
            System.out.println("  [!] Error reading accounts: " + e.getMessage());
        }

        return accountMap;
    }

    // ── Save HashMap back to JSON (as a List) ─────────────────────────────────
    //
    // JSON doesn't have a "HashMap" type — it stores arrays and objects.
    // We convert the HashMap values back to a List before serializing.
    // The result is the same clean JSON array as when we loaded it.

    public void saveAccounts(HashMap<String, Account> accountMap) {
        ensureDir(ACCOUNTS_FILE);

        // HashMap.values() returns a Collection of all Account objects
        List<Account> accountList = new ArrayList<>(accountMap.values());

        try (FileWriter writer = new FileWriter(ACCOUNTS_FILE)) {
            m_gson.toJson(accountList, writer); // serialize list to file
        } catch (IOException e) {
            System.out.println("  [!] Error saving accounts: " + e.getMessage());
        }
    }

    // ── Find one account by username ───────────────────────────────────────────
    // O(1) HashMap lookup — fast regardless of how many accounts exist.
    public Account findAccount(String username) {
        HashMap<String, Account> map = loadAccounts();
        return map.get(username.toLowerCase()); // null if not found
    }

    // ── Register a new account ─────────────────────────────────────────────────
    // Returns false if username already taken.
    public boolean registerAccount(Account newAccount) {
        HashMap<String, Account> map = loadAccounts();
        String key = newAccount.getUsername().toLowerCase();

        if (map.containsKey(key)) return false; // duplicate username

        map.put(key, newAccount); // add to the map
        saveAccounts(map);        // write updated map to disk
        return true;
    }

    // ── Get all accounts as a list (for admin view) ────────────────────────────
    public List<Account> getAllAccounts() {
        return new ArrayList<>(loadAccounts().values());
    }

    // ══════════════════════════════════════════════════════════════════════════
    //  MENU PERSISTENCE
    // ══════════════════════════════════════════════════════════════════════════

    // ── Load menu from JSON → LinkedHashMap ───────────────────────────────────
    //
    // The JSON structure is:
    //   { "Appetizer": [ {...}, {...} ], "Pizza": [ {...} ], ... }
    //
    // Gson maps this directly to Map<String, List<MenuItem>>.
    // We return a LinkedHashMap to preserve the insertion order of categories.

    public LinkedHashMap<String, List<MenuItem>> loadMenu() {
        File file = new File(MENU_FILE);
        LinkedHashMap<String, List<MenuItem>> menu = new LinkedHashMap<>();

        if (!file.exists()) {
            System.out.println("  [!] menu.json not found. Starting with empty menu.");
            return menu;
        }

        try (FileReader reader = new FileReader(file)) {
            Type mapType = new TypeToken<LinkedHashMap<String, List<MenuItem>>>() {}.getType();
            LinkedHashMap<String, List<MenuItem>> loaded = m_gson.fromJson(reader, mapType);

            if (loaded != null) menu = loaded;

        } catch (IOException e) {
            System.out.println("  [!] Error reading menu: " + e.getMessage());
        }

        return menu;
    }

    // ── Save the full menu map to JSON ─────────────────────────────────────────
    public void saveMenu(LinkedHashMap<String, List<MenuItem>> menu) {
        ensureDir(MENU_FILE);
        try (FileWriter writer = new FileWriter(MENU_FILE)) {
            m_gson.toJson(menu, writer);
        } catch (IOException e) {
            System.out.println("  [!] Error saving menu: " + e.getMessage());
        }
    }

    // ── Flatten all categories into one big list ───────────────────────────────
    // Used by SearchEngine which searches across all categories at once.
    public List<MenuItem> getAllMenuItems() {
        List<MenuItem> all = new ArrayList<>();
        for (List<MenuItem> items : loadMenu().values()) {
            all.addAll(items); // addAll appends the whole sub-list
        }
        return all;
    }

    // ── Get the highest existing menuID (to generate next unique ID) ───────────
    public int getMaxMenuID() {
        int max = 0;
        for (MenuItem item : getAllMenuItems()) {
            if (item.getMenuID() > max) max = item.getMenuID();
        }
        return max;
    }

    // ── Private helpers ────────────────────────────────────────────────────────

    // Creates the parent directory (e.g. "data/") if it doesn't exist.
    // Without this, FileWriter throws FileNotFoundException for "data/menu.json"
    // if the "data" folder was deleted.
    private void ensureDir(String filePath) {
        File parent = new File(filePath).getParentFile();
        if (parent != null && !parent.exists()) {
            parent.mkdirs(); // mkdirs() creates all missing parent directories
        }
    }
}
