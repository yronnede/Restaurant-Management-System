// =============================================================================
// SearchEngine.java
// =============================================================================
// PURPOSE : Contains all search and sort algorithms used in the system.
//   Keeping them in one dedicated class makes it easy to find, read, and
//   learn from each algorithm without digging through App.java.
//
// ALGORITHMS INCLUDED:
//   1. Bubble Sort    — sort menu items by price (ascending)
//   2. Binary Search  — find a menu item by ID in a SORTED list
//   3. Linear Search  — find menu items by partial name match
//
// DATA STRUCTURES USED:
//   - ArrayList<MenuItem>   input/output for sort and search
//   - PriorityQueue<MenuItem> used to collect and return cheapest-first results
//
// ALL methods are static — you call them as SearchEngine.bubbleSort(list)
// without needing to create a SearchEngine object.
// =============================================================================

import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;

public class SearchEngine {

    // ── ALGORITHM 1 : Bubble Sort ──────────────────────────────────────────────
    //
    // HOW IT WORKS:
    //   Repeatedly walk through the list comparing adjacent pairs.
    //   If the left item is MORE EXPENSIVE than the right, swap them.
    //   After each full pass, the most expensive unsorted item "bubbles up"
    //   to its correct position at the end.
    //
    // EXAMPLE (prices): [300, 85, 150, 55]
    //   Pass 1: compare 300>85 → swap → [85, 300, 150, 55]
    //           compare 300>150 → swap → [85, 150, 300, 55]
    //           compare 300>55  → swap → [85, 150, 55, 300]  ← 300 settled
    //   Pass 2: compare 85>150 → no swap
    //           compare 150>55 → swap → [85, 55, 150, 300]   ← 150 settled
    //   Pass 3: compare 85>55 → swap → [55, 85, 150, 300]    ← done!
    //
    // TIME COMPLEXITY : O(n²) — for each of n items, we do up to n comparisons.
    //   Fine for small menus (< 100 items). Use merge sort for large datasets.
    //
    // NOTE : This returns a NEW list and does NOT modify the original.
    //   That way the menu display order stays unchanged.

    public static List<MenuItem> bubbleSort(List<MenuItem> items) {

        // Step 1: Copy the original list so we don't disturb it
        List<MenuItem> sorted = new ArrayList<>(items);
        int n = sorted.size();

        // Step 2: Outer loop — we need at most n-1 passes
        for (int pass = 0; pass < n - 1; pass++) {

            boolean swapHappened = false; // optimization: stop early if already sorted

            // Step 3: Inner loop — compare adjacent pairs
            //   After each pass the last (pass) elements are already in place,
            //   so we only need to go up to (n - 1 - pass)
            for (int i = 0; i < n - 1 - pass; i++) {

                MenuItem left  = sorted.get(i);
                MenuItem right = sorted.get(i + 1);

                // Step 4: If left is MORE EXPENSIVE than right, swap them
                // compareTo() is defined in MenuItem: returns positive if left > right
                if (left.compareTo(right) > 0) {
                    sorted.set(i,     right);  // put the cheaper one on the left
                    sorted.set(i + 1, left);   // put the pricier one on the right
                    swapHappened = true;
                }
            }

            // Step 5: If no swap happened in this full pass, the list is already
            // sorted — no need to keep looping
            if (!swapHappened) break;
        }

        return sorted; // return the sorted copy
    }

    // ── ALGORITHM 2 : Binary Search ───────────────────────────────────────────
    //
    // HOW IT WORKS:
    //   Works ONLY on a list sorted by menuID (ascending).
    //   Instead of checking every item, we cut the list in half each time:
    //     1. Look at the MIDDLE item
    //     2. If its ID equals target → found!
    //     3. If its ID is less than target → target must be in the RIGHT half
    //     4. If its ID is greater than target → target must be in the LEFT half
    //     5. Repeat with the remaining half until found or nothing left
    //
    // EXAMPLE : Find ID=22 in [11, 12, 13, 21, 22, 23, 31, 32]
    //   low=0, high=7 → mid=3 → item[3].id=21 < 22 → search right half
    //   low=4, high=7 → mid=5 → item[5].id=23 > 22 → search left half
    //   low=4, high=4 → mid=4 → item[4].id=22 == 22 → FOUND at index 4!
    //
    // TIME COMPLEXITY : O(log n) — much faster than linear for large lists.
    //   For 1000 items: linear needs up to 1000 checks; binary needs only 10.
    //
    // IMPORTANT : The list MUST be sorted by menuID first.
    //   We sort it in the caller (App) with bubbleSort before calling this.

    public static MenuItem binarySearchByID(List<MenuItem> sortedByID, int targetID) {

        int low  = 0;                    // left boundary of search range
        int high = sortedByID.size() - 1; // right boundary of search range

        while (low <= high) {

            // Step 1: Find the middle index
            //   (low + high) / 2 could overflow for huge lists; this form is safer
            int mid = low + (high - low) / 2;

            MenuItem midItem = sortedByID.get(mid);
            int midID = midItem.getMenuID();

            // Step 2: Check the middle item
            if (midID == targetID) {
                return midItem;                  // FOUND — return it

            } else if (midID < targetID) {
                low = mid + 1;                   // target is in the RIGHT half

            } else {
                high = mid - 1;                  // target is in the LEFT half
            }
        }

        return null; // not found
    }

    // ── ALGORITHM 3 : Linear Search by name (partial match) ───────────────────
    //
    // HOW IT WORKS:
    //   Walk through every item from start to finish.
    //   Check if the item's name CONTAINS the search keyword (case-insensitive).
    //   Collect all matches and return them sorted cheapest-first using a
    //   PriorityQueue.
    //
    // EXAMPLE : keyword="chi"
    //   Items: Garlic Bread, Chicken Wings, BBQ Chicken, Iced Tea
    //   Match: "Chicken Wings" contains "chi" ✓
    //   Match: "BBQ Chicken"   contains "chi" ✓
    //   Result (PriorityQueue orders by price): [Chicken Wings P180, BBQ Chicken P320]
    //
    // WHY PriorityQueue?
    //   A PriorityQueue automatically keeps items in sorted order.
    //   When you poll() from it, you always get the "smallest" item first.
    //   Since MenuItem implements Comparable by price, the cheapest item
    //   always comes out first — no extra sorting step needed.
    //
    // TIME COMPLEXITY : O(n log n) — O(n) for the scan, O(log n) per PQ insert.

    public static List<MenuItem> linearSearchByName(List<MenuItem> allItems, String keyword) {

        // Convert keyword to lowercase once — cheaper than converting inside the loop
        String lowerKeyword = keyword.toLowerCase();

        // PriorityQueue orders results cheapest-first automatically
        // It uses MenuItem.compareTo() (price comparison) to decide the order
        PriorityQueue<MenuItem> resultQueue = new PriorityQueue<>();

        // Step: Check EVERY item (linear = one by one, start to finish)
        for (MenuItem item : allItems) {
            String lowerName = item.getItemName().toLowerCase();

            // contains() checks if lowerKeyword appears anywhere in lowerName
            if (lowerName.contains(lowerKeyword)) {
                resultQueue.add(item); // PQ inserts in price-sorted position
            }
        }

        // Drain the PriorityQueue into a regular list (comes out cheapest first)
        List<MenuItem> results = new ArrayList<>();
        while (!resultQueue.isEmpty()) {
            results.add(resultQueue.poll()); // poll() removes and returns the cheapest
        }

        return results;
    }

    // ── ALGORITHM 4 : Sort by price using PriorityQueue ───────────────────────
    //
    // Alternative to bubble sort — faster and simpler to write.
    // Add all items into a PriorityQueue, then drain it.
    // Since MenuItem.compareTo() compares by price, items come out cheapest first.
    //
    // This demonstrates that PriorityQueue IS a sorting tool, not just a queue.

    public static List<MenuItem> sortByPricePQ(List<MenuItem> items) {
        PriorityQueue<MenuItem> pq = new PriorityQueue<>(items); // add all at once
        List<MenuItem> sorted = new ArrayList<>();
        while (!pq.isEmpty()) {
            sorted.add(pq.poll()); // cheapest first
        }
        return sorted;
    }
}
