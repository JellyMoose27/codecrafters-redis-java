package server;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;

public class ListState {
    private final ArrayDeque<String> elements = new ArrayDeque<>();
    private final ArrayDeque<CompletableFuture<String>> waitingClients = new ArrayDeque<>();

    public String popOrWait() throws InterruptedException, ExecutionException {
        CompletableFuture<String> newFuture;
        synchronized (this) {
            if (elements.isEmpty()) {
                newFuture = new CompletableFuture<>();
                waitingClients.addLast(newFuture);
            }
            else return elements.pollFirst();
        }
        try {
            return newFuture.get();
        } catch (InterruptedException e) {
            synchronized (this) {
                waitingClients.remove(newFuture);
            }
            throw e;
        }
    }

    public void push(String value) {
        CompletableFuture<String> oldestWaiter = null;
        synchronized (this) {
            if (waitingClients.isEmpty()) {
                elements.addLast(value);
            }
            else {
                oldestWaiter = waitingClients.pollFirst();
            }
        }
        if (oldestWaiter != null)
            oldestWaiter.complete(value);
    }

    public void pushFirst(String value) {
        CompletableFuture<String> oldestWaiter = null;
        synchronized (this) {
            if (waitingClients.isEmpty()) {
                elements.addFirst(value);
            }
            else {
                oldestWaiter = waitingClients.pollFirst();
            }
        }
        if (oldestWaiter != null)
            oldestWaiter.complete(value);
    }

    public synchronized String pop() {
        return elements.pollFirst();
    }

    public synchronized int size() {
        return elements.size();
    }

    public synchronized int getLastIndex() {
        return elements.size() - 1;
    }

    public synchronized List<String> range(int start, int stop) {
        List<String> res = new ArrayList<>();

        if (start > stop || start >= elements.size()) {
            return res;
        }

        Iterator<String> iterator = elements.iterator();
        int index = 0;

        while (iterator.hasNext() && index <= stop) {
            String element = iterator.next();

            if (index >= start) {
                res.add(element);
            }

            index++;
        }

        return res;
    }
}