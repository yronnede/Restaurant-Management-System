// =============================================================================
// OrderQueue.java
// =============================================================================
// PURPOSE : Simulates a kitchen order queue — orders are taken at the front
//   desk and sent to the kitchen for processing in the order they arrived.
//
// DATA STRUCTURES USED:
//
//   Queue<Bill> — the kitchen queue (FIFO: first order in = first order served)
//   ──────────────────────────────────────────────────────────────────────────
//   FIFO = First In, First Out. Like a real queue at a restaurant:
//   the first customer to order gets their food first.
//   We use LinkedList as the underlying implementation because it efficiently
//   supports both adding to the tail and removing from the head.
//
//   Stack<Bill> — completed orders history (LIFO: last completed = on top)
//   ──────────────────────────────────────────────────────────────────────────
//   LIFO = Last In, First Out. Like a stack of plates: the last one placed on
//   top is the first one you pick up.
//   We use it for the completed orders log — the most recent completion is
//   always on top, making it easy to view "last completed order."
//
// QUEUE vs STACK SUMMARY:
//   Queue → use when ORDER MATTERS and first-come-first-served is needed
//   Stack → use when you need to UNDO or access the MOST RECENT item
// =============================================================================

import java.util.LinkedList;
import java.util.Queue;
import java.util.Stack;

public class OrderQueue {

    // FIFO queue — pending orders waiting to be prepared by kitchen
    private Queue<Bill> m_pendingOrders;

    // LIFO stack — completed (served) orders, newest on top
    private Stack<Bill> m_completedOrders;

    // Running counter so each order gets a unique sequential number
    private int m_nextOrderNumber;

    public OrderQueue() {
        // LinkedList implements the Queue interface — good general-purpose choice
        this.m_pendingOrders   = new LinkedList<>();
        this.m_completedOrders = new Stack<>();
        this.m_nextOrderNumber = 1;
    }

    // ── Enqueue (add to kitchen queue) ─────────────────────────────────────────
    // offer() adds a Bill to the TAIL of the queue (the "back of the line").
    // Returns the order number assigned.
    public int enqueueOrder(Bill bill) {
        m_pendingOrders.offer(bill);
        return m_nextOrderNumber++;
    }

    // ── Dequeue (kitchen serves next order) ───────────────────────────────────
    // poll() removes and returns the Bill at the HEAD of the queue (next up).
    // Returns null if there are no pending orders — always check before using!
    public Bill dequeueOrder() {
        Bill served = m_pendingOrders.poll(); // removes from the front
        if (served != null) {
            m_completedOrders.push(served);  // push onto the completed stack
        }
        return served;
    }

    // ── Peek at next order (without removing it) ───────────────────────────────
    // peek() looks at the front of the queue but does NOT remove it.
    // Useful for the kitchen to see what's coming next without changing state.
    public Bill peekNextOrder() {
        return m_pendingOrders.peek();
    }

    // ── View last completed order (top of stack) ───────────────────────────────
    // Stack.peek() looks at the top item without removing it.
    public Bill peekLastCompleted() {
        if (m_completedOrders.isEmpty()) return null;
        return m_completedOrders.peek(); // top of stack = most recently completed
    }

    // ── Status checks ─────────────────────────────────────────────────────────
    public boolean hasPendingOrders()   { return !m_pendingOrders.isEmpty();   }
    public boolean hasCompletedOrders() { return !m_completedOrders.isEmpty(); }
    public int     pendingCount()       { return m_pendingOrders.size();        }
    public int     completedCount()     { return m_completedOrders.size();      }

    // ── Print kitchen queue status ─────────────────────────────────────────────
    public void printQueueStatus() {
        System.out.println("\n  +------ KITCHEN ORDER QUEUE ------+");
        System.out.printf ("  | Pending   : %-4d orders          |%n", pendingCount());
        System.out.printf ("  | Completed : %-4d orders          |%n", completedCount());
        System.out.println("  +---------------------------------+");

        if (hasPendingOrders()) {
            Bill next = peekNextOrder();
            System.out.printf("  | Next up   : Bill #%03d (%-10s)|%n",
                next.getBillID(),
                next.getCustomer() != null
                    ? next.getCustomer().getFirstname()
                    : "Walk-in");
        }
        System.out.println("  +---------------------------------+");
    }
}
