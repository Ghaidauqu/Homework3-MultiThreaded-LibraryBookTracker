import java.io.*;
import java.util.ArrayList;

public class FileReaderThread extends Thread {

    private final File catalogFile;           
    private final ArrayList<Book> books;      
    private final int[] stats;               

    private static final int VALID = 0;
    private static final int ERRORS = 3;

    public FileReaderThread(File catalogFile, ArrayList<Book> books, int[] stats) {
        this.catalogFile = catalogFile;
        this.books = books;
        this.stats = stats;
    }

    @Override
    public void run() {
        try {
            BufferedReader reader = new BufferedReader(new FileReader(catalogFile));
            String line;

            while ((line = reader.readLine()) != null) {
                try {
                    Book b = LibraryBookTracker.parseBookLine(line); // use your existing helper
                    books.add(b);
                    stats[VALID]++;

                } catch (Exception e) {
                    stats[ERRORS]++;
                    LibraryBookTracker.logError(catalogFile, line, e);
                }
            }

            reader.close();

        } catch (Exception e) {
            stats[ERRORS]++;
            LibraryBookTracker.logError(catalogFile, "Reading catalog file", e);
        }
    }
}