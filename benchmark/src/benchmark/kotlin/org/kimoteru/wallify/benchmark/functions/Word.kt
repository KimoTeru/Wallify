package org.kimoteru.wallify.benchmark.functions

/** What a control is called on screen, in both languages of the app. */
internal enum class Word(val english: String, val russian: String) {
    AllPhotos("All photos", "Все фото"),
    Curated("Curated", "Подборки"),
    Collections("Collections", "Коллекции"),
    Random("Random", "Случайные"),
    Studio("Studio", "Студия"),
    Settings("Settings", "Настройки"),

    Back("Back", "Назад"),
    Close("Close", "Закрыть"),
    Clear("Clear", "Очистить"),
    Save("Save", "Сохранить"),
    Apply("Apply", "Применить"),

    PhotoOfTheDay("Photo of the day", "Фото дня"),
    SearchPhotos("Search photos", "Поиск фото"),
    SearchFilters("Search filters", "Фильтры поиска"),
    Authors("Authors", "Авторы"),
    Photos("Photos", "Фото"),
    Portrait("Portrait", "Портретная"),
    Latest("Latest", "Новые"),
    Refresh("Refresh", "Обновить"),

    PhotoByJane("Photo by Jane Example on Unsplash", "Фото: Jane Example, Unsplash"),
    AboutThePhoto("About the photo", "О фото"),
    YourCollections("Your collections", "Ваши коллекции"),
    EditPhoto("Edit photo", "Изменить фото"),
    Share("Share the photo", "Поделиться фото"),
    Download("Download", "Скачать"),
    CancelTheDownload("Cancel the download", "Отменить загрузку"),
    OpenDownloads("Open downloads", "Открыть загрузки"),
    InTheQueue("In the queue", "В очереди"),

    SetAsWallpaper("Set as wallpaper", "Установить обои"),
    HomeScreen("Home screen", "Рабочий стол"),
    LockScreen("Lock screen", "Блокировка"),
    BothScreens("Both", "Оба"),
    SameFraming("Same framing for both", "Одинаковый кадр"),
    Set("Set", "Установить"),
    GettingThePhoto("Getting the photo…", "Готовим фото…"),

    NewCollection("New collection", "Новая коллекция"),
    EditCollection("Edit collection", "Изменить коллекцию"),
    DeleteCollection("Delete collection", "Удалить коллекцию"),

    EditProfile("Edit profile", "Изменить профиль"),
    SignOut("Sign out", "Выйти"),
    SignIn("Sign in with Unsplash", "Войти через Unsplash")
}