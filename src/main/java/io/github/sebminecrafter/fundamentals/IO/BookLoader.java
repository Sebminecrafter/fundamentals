package io.github.sebminecrafter.fundamentals.IO;

import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BookMeta;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.util.function.Supplier;

import static io.github.sebminecrafter.fundamentals.Main.lang;
import static io.github.sebminecrafter.fundamentals.Main.logger;

/// Loads a text file for use as a book {@link ItemStack}
public class BookLoader {
    /// The max length for a book page
    private final static int MAX_LENGTH = 1024;
    /// The file to load the text from
    private final File file;
    /// A supplier for the title string
    private final Supplier<String> title;
    /// A supplier for the author string
    private final Supplier<String> author;
    /// The full text of the book
    private String text;
    /// The current book item
    private ItemStack currentBook;

    /**
     * Constructs a new {@link BookLoader} with the given parameters
     * @param file The file to load text from
     * @param title A supplier for the title string
     * @param author A supplier for the author string
     */
    public BookLoader(File file, Supplier<String> title, Supplier<String> author) {
        this.file = file;
        this.title = title;
        this.author = author;
    }

    /// Loads this {@link BookLoader} with its current values
    public void load() {
        loadText();
        loadBook();
    }

    /**
     * Gets the current book as an {@link ItemStack}
     * @return an {@link ItemStack} of the book
     */
    public ItemStack getBook() {
        return currentBook;
    }

    /// Loads the book using current data
    private void loadBook() {
        ItemStack book = new ItemStack(Material.WRITTEN_BOOK);
        ItemMeta iMeta = book.getItemMeta();
        if (!(iMeta instanceof BookMeta meta)) {
            currentBook = currentBook == null ? book : currentBook;
            return;
        }
        meta.setTitle(title.get());
        meta.setAuthor(author.get());

        // Iterate through rules text and form book
        int length = 0;
        StringBuilder currentPage = new StringBuilder();
        for (String word : text.split(" ")) {
            if (word.equals("NEXT_PAGE")) {
                meta.addPage(currentPage.toString());
                currentPage = new StringBuilder();
                length = 0;
                continue;
            } else if (word.equals("NEW_LINE")) {
                currentPage.append("\n");
                length += 73;
                continue;
            }

            if (word.isBlank()) continue;

            boolean needsSpace = !currentPage.isEmpty() && currentPage.charAt(currentPage.length() - 1) != '\n';
            String piece = needsSpace ? " " + word : word;

            if (length + piece.length() >= MAX_LENGTH) {
                if (!currentPage.isEmpty()) {
                    meta.addPage(currentPage.toString());
                    currentPage = new StringBuilder();
                    length = 0;
                }
                piece = word;
                if (piece.length() >= MAX_LENGTH) {
                    piece = piece.substring(0, MAX_LENGTH - 4) + "...";
                }
            }
            currentPage.append(piece);
            length += piece.length();
        }
        if (!currentPage.isEmpty()) {
            meta.addPage(currentPage.toString());
        }

        book.setItemMeta(meta);

        currentBook = book;
    }

    /// Loads the text from file and formats it, then stores to {@code text}
    private void loadText() {
        String prevText = (text != null ? text : "");
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            text = reader.readAllAsString();
        } catch (IOException e) {
            text = prevText;
            logger.log("BookLoader failed to load " + file.getName());
        }
        // Remove line endings as they cause issues with parsing. Replace with spaces.
        text = text.replace("\r", "")
            .replace("\n", " ");
        text = lang.formatColors(text);
    }
}