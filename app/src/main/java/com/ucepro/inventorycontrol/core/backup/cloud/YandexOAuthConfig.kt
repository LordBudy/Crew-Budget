package com.ucepro.inventorycontrol.core.backup.cloud

object YandexOAuthConfig {
    // Возьми Client ID из настроек приложения в Яндекс OAuth
    const val CLIENT_ID = "61123c399e1849de9e22682d27a6f763"

    // Должен быть ДОБАВЛЕН в настройках OAuth приложения как redirect URI
    const val REDIRECT_URI = "inventorycontrol://oauth/yandex"

    // Нам нужен доступ строго к папке приложения на Диске (app-folder)
    const val SCOPE = "cloud_api:disk.app_folder"
}
