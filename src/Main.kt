import java.io.File
import java.util.*

data class Book(
    val id: Int,
    val title: String,
    val author: String,
    val year: Int,
    val genre: String,
    val isRead: Boolean = false,
    val rating: Int? = null,
    val location: String = ""
) {
    fun toFileFormat(): String = "$id|$title|$author|$year|$genre|$isRead|$rating|$location"

    override fun toString(): String {
        val readStatus = if (isRead) "✓ Прочитана" else "○ Не прочитана"
        val ratingText = rating?.let { "Оценка: $it/5" } ?: "Без оценки"
        return """
        ID: $id - $readStatus
        Название: $title
        Автор: $author
        Год: $year
        Жанр: $genre
        $ratingText
        """.trimIndent()
    }
}

data class ReadingStat(
    val totalBooks: Int,
    val readBooks: Int,
    val favoriteGenre: String,
    val averageRating: Double
)

class LibraryManager {
    private val books = mutableListOf<Book>()
    private var nextId = 1
    private val libraryFile = File("library.txt")

    init {
        loadBooks()
    }

    fun addBook(title: String, author: String, year: Int, genre: String) {
        val book = Book(nextId++, title, author, year, genre)
        books.add(book)
        saveBooks()
    }

    fun markAsRead(id: Int, rating: Int? = null) {
        val book = findBookById(id)
        if (book != null) {
            val updatedBook = book.copy(isRead = true, rating = rating)
            books[books.indexOf(book)] = updatedBook
            saveBooks()
        }
    }

    fun getAllBooks(): List<Book> = books.toList()
    fun getReadBooks(): List<Book> = books.filter { it.isRead }
    fun getUnreadBooks(): List<Book> = books.filter { !it.isRead }

    fun searchByTitle(title: String): List<Book> =
        books.filter { it.title.contains(title, ignoreCase = true) }

    fun searchByAuthor(author: String): List<Book> =
        books.filter { it.author.contains(author, ignoreCase = true) }

    fun searchByGenre(genre: String): List<Book> =
        books.filter { it.genre.contains(genre, ignoreCase = true) }

    fun searchByYear(year: Int): List<Book> =
        books.filter { it.year == year }

    fun getStatistics(): ReadingStat {
        if (books.isEmpty()) {
            return ReadingStat(0, 0, "Нет данных", 0.0)
        }

        val readBooks = books.count { it.isRead }

        // Самый популярный жанр
        val favoriteGenre = books.groupingBy { it.genre }
            .eachCount()
            .maxByOrNull { it.value }
            ?.key ?: "Нет данных"

        // Средняя оценка
        val ratings = books.filter { it.rating != null }.mapNotNull { it.rating }
        val averageRating = if (ratings.isNotEmpty()) {
            ratings.average()
        } else {
            0.0
        }

        return ReadingStat(
            totalBooks = books.size,
            readBooks = readBooks,
            favoriteGenre = favoriteGenre,
            averageRating = averageRating
        )
    }

    fun getRecommendations(): List<Book> {
        if (books.isEmpty()) return emptyList()

        // Находим самый популярный жанр среди прочитанных книг
        val readGenres = books.filter { it.isRead }
            .groupingBy { it.genre }
            .eachCount()

        if (readGenres.isEmpty()) {
            // Если нет прочитанных книг, рекомендуем книги самых популярных жанров
            val popularGenres = books.groupingBy { it.genre }
                .eachCount()
                .entries.sortedByDescending { it.value }
                .take(3)
                .map { it.key }

            return books.filter { book ->
                book.genre in popularGenres && !book.isRead
            }.take(5)
        }

        // Рекомендуем книги в любимых жанрах
        val favoriteGenres = readGenres.entries
            .sortedByDescending { it.value }
            .take(3)
            .map { it.key }

        return books.filter { book ->
            book.genre in favoriteGenres && !book.isRead
        }.take(5)
    }

    private fun findBookById(id: Int): Book? = books.find { it.id == id }

    private fun loadBooks() {
        if (libraryFile.exists()) {
            libraryFile.readLines().forEach { line ->
                if (line.isNotBlank()) {
                    val parts = line.split("|")
                    if (parts.size >= 8) {
                        val book = Book(
                            id = parts[0].toInt(),
                            title = parts[1],
                            author = parts[2],
                            year = parts[3].toInt(),
                            genre = parts[4],
                            isRead = parts[5].toBoolean(),
                            rating = parts[6].takeIf { it.isNotBlank() }?.toIntOrNull(),
                            location = parts[7]
                        )
                        books.add(book)
                        nextId = maxOf(nextId, book.id + 1)
                    }
                }
            }
        }
    }

    private fun saveBooks() {
        val content = books.joinToString("\n") { it.toFileFormat() }
        libraryFile.writeText(content)
    }
}

fun main() {
    val scanner = Scanner(System.`in`)
    val library = LibraryManager()

    while (true) {
        println("\n=== ДОМАШНЯЯ БИБЛИОТЕКА ===")
        println("1. Все книги")
        println("2. Добавить книгу")
        println("3. Найти книгу")
        println("4. Отметить как прочитанную")
        println("5. Статистика")
        println("6. Рекомендации")
        println("0. Выход")
        print("Выберите действие: ")

        when (scanner.nextInt()) {
            1 -> showAllBooks(library)
            2 -> addBook(library, scanner)
            3 -> searchBook(library, scanner)
            4 -> markBookAsRead(library, scanner)
            5 -> showStatistics(library)
            6 -> showRecommendations(library)
            0 -> {
                println("Выход из программы.")
                return
            }
            else -> println("Неверный выбор")
        }

        scanner.nextLine()
        println("\nНажмите Enter для продолжения...")
        scanner.nextLine()
    }
}

fun showAllBooks(library: LibraryManager) {
    val books = library.getAllBooks()
    if (books.isEmpty()) {
        println("Библиотека пуста")
        return
    }

    println("\n=== ВСЕ КНИГИ (${books.size}) ===")
    books.forEach {
        println(it)
        println("-".repeat(30))
    }
}

fun addBook(library: LibraryManager, scanner: Scanner) {
    scanner.nextLine()

    println("\n=== ДОБАВЛЕНИЕ НОВОЙ КНИГИ ===")

    print("Название: ")
    val title = scanner.nextLine()

    print("Автор: ")
    val author = scanner.nextLine()

    print("Год издания: ")
    val year = scanner.nextInt()

    scanner.nextLine()
    print("Жанр: ")
    val genre = scanner.nextLine()

    library.addBook(title, author, year, genre)
    println("Книга добавлена!")
}

fun searchBook(library: LibraryManager, scanner: Scanner) {
    println("\n=== ПОИСК КНИГИ ===")
    println("1. По названию")
    println("2. По автору")
    println("3. По жанру")
    println("4. По году")
    print("Выберите тип поиска: ")

    scanner.nextLine()

    print("Введите запрос: ")
    val query = scanner.nextLine()

    val results = when (scanner.nextInt()) {
        1 -> library.searchByTitle(query)
        2 -> library.searchByAuthor(query)
        3 -> library.searchByGenre(query)
        4 -> library.searchByYear(query.toIntOrNull() ?: 0)
        else -> emptyList()
    }

    if (results.isEmpty()) {
        println("Книги не найдены")
    } else {
        println("\nНайдено ${results.size} книг:")
        results.forEach {
            println(it)
            println("-".repeat(30))
        }
    }
}

fun markBookAsRead(library: LibraryManager, scanner: Scanner) {
    scanner.nextLine()

    print("Введите ID книги: ")
    val id = scanner.nextInt()

    print("Поставить оценку? (y/n): ")
    scanner.nextLine()
    val choice = scanner.nextLine()

    if (choice.equals("y", ignoreCase = true)) {
        print("Оценка (1-5): ")
        val rating = scanner.nextInt()
        if (rating in 1..5) {
            library.markAsRead(id, rating)
            println("Книга отмечена как прочитанная с оценкой $rating/5")
        } else {
            println("Оценка должна быть от 1 до 5")
        }
    } else {
        library.markAsRead(id)
        println("Книга отмечена как прочитанная без оценки")
    }
}

fun showStatistics(library: LibraryManager) {
    val stats = library.getStatistics()

    println("\n=== СТАТИСТИКА БИБЛИОТЕКИ ===")
    println("Всего книг: ${stats.totalBooks}")
    println("Прочитано: ${stats.readBooks}")
    println("Не прочитано: ${stats.totalBooks - stats.readBooks}")
    println("Любимый жанр: ${stats.favoriteGenre}")
    println("Средняя оценка: ${"%.1f".format(stats.averageRating)}")

    // Дополнительная статистика
    println("\nПрочитанные книги: ${library.getReadBooks().size}")
    println("Непрочитанные книги: ${library.getUnreadBooks().size}")
}

fun showRecommendations(library: LibraryManager) {
    val recommendations = library.getRecommendations()

    println("\n=== РЕКОМЕНДАЦИИ ===")
    if (recommendations.isEmpty()) {
        println("Нет рекомендаций. Добавьте больше книг в библиотеку.")
    } else {
        println("Рекомендуем к прочтению:")
        recommendations.forEachIndexed { index, book ->
            println("${index + 1}. ${book.title} - ${book.author} (${book.genre})")
        }
    }
}
