import java.io.*;
import java.time.LocalDateTime;
import java.util.ArrayList;

public class LibraryBookTracker {

    public static final int VALID  = 0;
    public static final int SEARCH = 1;
    public static final int ADDED  = 2;
    public static final int ERRORS = 3;

    public static void main(String[] args) {

        File catalog = null;

        ArrayList<Book> books = new ArrayList<>();
        int[] stats = new int[4];

        try {
            if (args.length < 2) {
                throw new InsufficientArgumentsException("Not enough arguments.");
            }

            if (!args[0].endsWith(".txt")) {
                throw new InvalidFileNameException("Catalog file must end with .txt");
            }

            catalog = new File(args[0]);
            if (catalog.getParentFile() != null) {
                catalog.getParentFile().mkdirs();
            }
            if (!catalog.exists()) {
                catalog.createNewFile();
            }

            File operationsFile = new File(args[1]);
            if (!operationsFile.exists()) {
                throw new FileNotFoundException(
                        "Operations file not found: " + args[1]);
            }

            System.out.printf("%-30s %-20s %-15s %5s%n",
                    "Title", "Author", "ISBN", "Copies");

    
            FileReaderThread fileThread =
                    new FileReaderThread(catalog, books, stats);

            Thread opThread =
                    new Thread(new OperationAnalyzer(
                            catalog, operationsFile, books, stats));

            fileThread.start();
            fileThread.join();   

            opThread.start();
            opThread.join();     

        } catch (Exception e) {
            stats[ERRORS]++;
            if (catalog != null) {
                logError(catalog, "Program arguments", e);
            }
            System.out.println("ERROR: " + e.getMessage());
        }

        System.out.println();
        System.out.println(
                "Number of valid records processed from the catalog file: "
                        + stats[VALID]);
        System.out.println(
                "Number of search results: " + stats[SEARCH]);
        System.out.println(
                "Number of books added: " + stats[ADDED]);
        System.out.println(
                "Number of errors encountered: " + stats[ERRORS]);

        System.out.println();
        System.out.println(
                "Thank you for using the Library Book Tracker.");
    }

    public static Book parseBookLine(String line)
            throws BookCatalogException {

        String[] parts = line.split(":");
        if (parts.length != 4) {
            throw new MalformedBookEntryException("Wrong book format");
        }

        String title  = parts[0].trim();
        String author = parts[1].trim();
        String isbn   = parts[2].trim();

        int copies;
        try {
            copies = Integer.parseInt(parts[3].trim());
        } catch (NumberFormatException e) {
            throw new MalformedBookEntryException(
                    "Copies must be a number");
        }

        if (title.isEmpty() || author.isEmpty()) {
            throw new MalformedBookEntryException(
                    "Title or Author is empty");
        }

        if (!isValidISBN(isbn)) {
            throw new InvalidISBNException(
                    "ISBN must be 13 digits");
        }

        if (copies <= 0) {
            throw new MalformedBookEntryException(
                    "Copies must be > 0");
        }

        return new Book(title, author, isbn, copies);
    }

    public static boolean isValidISBN(String isbn) {
        if (isbn.length() != 13) return false;
        for (int i = 0; i < isbn.length(); i++) {
            if (!Character.isDigit(isbn.charAt(i))) {
                return false;
            }
        }
        return true;
    }

    public static void printBook(Book b) {
        System.out.printf("%-30s %-20s %-15s %5d%n",
                b.title, b.author, b.isbn, b.copies);
    }

    public static void logError(File catalog,
                                String text,
                                Exception e) {
        try {
            File dir = (catalog.getParentFile() != null)
                    ? catalog.getParentFile()
                    : new File(".");
            BufferedWriter writer =
                    new BufferedWriter(
                            new FileWriter(
                                    new File(dir, "errors.log"), true));
            writer.write(LocalDateTime.now()
                    + " | " + text
                    + " | " + e.getMessage());
            writer.newLine();
            writer.close();
        } catch (IOException ignored) { }
    }
}