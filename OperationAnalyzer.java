import java.io.*;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;

public class OperationAnalyzer implements Runnable {

    private final File catalogFile;           
    private final File operationsFile;        
    private final ArrayList<Book> books;      
    private final int[] stats;                

    private static final int SEARCH = 1;
    private static final int ADDED  = 2;
    private static final int ERRORS = 3;

    public OperationAnalyzer(File catalogFile, File operationsFile, ArrayList<Book> books, int[] stats) {
        this.catalogFile = catalogFile;
        this.operationsFile = operationsFile;
        this.books = books;
        this.stats = stats;
    }

    @Override
    public void run() {
        try {
            BufferedReader br = new BufferedReader(new FileReader(operationsFile));
            String operation;

            while ((operation = br.readLine()) != null) {
                operation = operation.trim();
                if (operation.isEmpty()) continue;

                if (operation.length() == 13 && LibraryBookTracker.isValidISBN(operation)) {
                    isbnSearch(operation);

                } else if (operation.contains(":")) {
                    addBook(operation);

                } else {
                    titleSearch(operation);
                }
            }

            br.close();

        } catch (Exception e) {
            stats[ERRORS]++;
            LibraryBookTracker.logError(catalogFile, "Reading operations file", e);
        }
    }

    private void isbnSearch(String isbn) {
        try {
            int count = 0;
            for (Book b : books) {
                if (b.isbn.equals(isbn)) count++;
            }

            if (count > 1) {
                Exception ex = new DuplicateISBNException("Duplicate ISBN found: " + isbn);
                stats[ERRORS]++;
                LibraryBookTracker.logError(catalogFile, isbn, ex);
                return;
            }

            for (Book b : books) {
                if (b.isbn.equals(isbn)) {
                    LibraryBookTracker.printBook(b);
                    stats[SEARCH]++;
                }
            }

        } catch (Exception e) {
            stats[ERRORS]++;
            LibraryBookTracker.logError(catalogFile, isbn, e);
        }
    }

    private void addBook(String operation) {
        try {
            Book newBook = LibraryBookTracker.parseBookLine(operation);
            books.add(newBook);
            stats[ADDED]++;

            Collections.sort(books, new Comparator<Book>() {
                @Override
                public int compare(Book b1, Book b2) {
                    return b1.title.compareToIgnoreCase(b2.title);
                }
            });

            BufferedWriter writer = new BufferedWriter(new FileWriter(catalogFile));
            for (Book b : books) {
                writer.write(b.title + ":" + b.author + ":" + b.isbn + ":" + b.copies);
                writer.newLine();
            }
            writer.close();

            LibraryBookTracker.printBook(newBook);

        } catch (Exception e) {
            stats[ERRORS]++;
            LibraryBookTracker.logError(catalogFile, operation, e);
        }
    }

    private void titleSearch(String keyword) {
        try {
            for (Book b : books) {
                if (b.title.toLowerCase().contains(keyword.toLowerCase())) {
                    LibraryBookTracker.printBook(b);
                    stats[SEARCH]++;
                }
            }
        } catch (Exception e) {
            stats[ERRORS]++;
            LibraryBookTracker.logError(catalogFile, keyword, e);
        }
    }
}