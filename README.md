# LunaGC-4.8.0

Только русский

Мой тгк - [Telegram-канал](https://t.me/azfdagg_vi)

Пожалуйста, если вы заинтересованны в теме 4.8 - поддержите проект чуточкой исправлениями. Всем кто содействует - благодарен.

# Гайд для начала

Гайд минимальный, думаю все и так все понимают


## Вам нужен прокси для этого сервера.
- Тутор для фиддлера - 
1. Скачать и установить fiddler.
2. tools options - HTTPS - Cpature HTTPS CONNECTS - DECRYPT HTTPS traffic - Ignore server certificate errors.
подтвердить установку сертификата, нажать ок внизу окна.
3. зайти в fiddlerScript и вставить скрипт из файла ниже - Save script. На время входа не закрываем фиддлер.
- Скрипт находится тут [Это ссылка](https://github.com/azfdagg/LunaGC_4.8.0/blob/main/docs/fiddler_script.txt).

## Хэндбукам можете не верить, они старые. Как и названию сгенерированного файла
## Ничо не работает кста почти

## Все что нужно:

- Джаву скачать тут [Java 17](https://www.oracle.com/java/technologies/javase/jdk17-archive-downloads.html)
- Монго тут [MongoDB Community Server](https://www.mongodb.com/try/download/community)
- Получить 4.8 версию можно тут :


| Download link | Package size |
| :---: | :---: | :---: |
| [GenshinImpact_4.8.0.zip.001](https://autopatchhk.yuanshen.com/client_app/download/pc_zip/20240705190845_sEVV7ebRBuMrOheE/GenshinImpact_4.8.0.zip.001) | 10.0 GB |
| [GenshinImpact_4.8.0.zip.002](https://autopatchhk.yuanshen.com/client_app/download/pc_zip/20240705190845_sEVV7ebRBuMrOheE/GenshinImpact_4.8.0.zip.002) | 10.0 GB |
| [GenshinImpact_4.8.0.zip.003](https://autopatchhk.yuanshen.com/client_app/download/pc_zip/20240705190845_sEVV7ebRBuMrOheE/GenshinImpact_4.8.0.zip.003) | 10.0 GB |
| [GenshinImpact_4.8.0.zip.004](https://autopatchhk.yuanshen.com/client_app/download/pc_zip/20240705190845_sEVV7ebRBuMrOheE/GenshinImpact_4.8.0.zip.004) | 10.0 GB |
| [GenshinImpact_4.8.0.zip.005](https://autopatchhk.yuanshen.com/client_app/download/pc_zip/20240705190845_sEVV7ebRBuMrOheE/GenshinImpact_4.8.0.zip.005) | 10.0 GB |
| [GenshinImpact_4.8.0.zip.006](https://autopatchhk.yuanshen.com/client_app/download/pc_zip/20240705190845_sEVV7ebRBuMrOheE/GenshinImpact_4.8.0.zip.006) | 8.6 GB |



- Убедитесь, что скачали все нужные зависимости.
- Положите [Astrolabe.dll](https://github.com/azfdagg/4.8_patch/raw/main/Astrolabe.dll) и [mihoyonet.dll](https://github.com/azfdagg/4.8_patch/raw/main/mihoyonet.dll) в папку GenshinImpact_Data/Plugins/
- Скачайте ресурсы от 5.0 [Ресурсы](https://gitlab.com/YuukiPS/GC-Resources/-/archive/5.0/GC-Resources-5.0.zip), и киньте в папку с сервером, обозвав саму папку ресурсов `resources`.
- Создайте config.json и установите следующие значения (я пока не разобрался как json поменять стандартный сорри): 
```json
{
  ...
  "server": {
    ...
    "game": {
      ...
      "useXorEncryption": true,
      ...
      "logPackets": "ALL",
      ...
      "gameOptions": {
        ...
        "sceneEntityLimit": 65535,
        ...
        "resinOptions": {
          ...
          "cap": 200,
          ...
        },
        ...
      },
      ...
      "visionOptions": [
        ...
        {
          "name": "VISION_LEVEL_LITTLE_REMOTE",
          "visionRange": 160,
          "gridWidth": 40
        },
        ...
      ]
    },
    "dispatch": {
      ...
      "encryptionKey": "w0CkFvgz0lq8bWtyhoSbkHVzWQyK5hRcyFVOFmSum0g=",
      "dispatchKey": "OgwWLBQEB/CnWVoJCKo+Uk7wFmUU/5boId9JKavdTcE=",
      ...
    },
    ...
  },
  ...
}
```
- Запустите сервер
- Удачи


**Компиляция**:

[Java Development Kit 17 | JDK](https://oracle.com/java/technologies/javase/jdk17-archive-downloads.html) выше не стоит

Клонируйте репо и запустите

```shell
.\gradlew.bat
.\gradlew.bat jar
```

### Jar файл будет в корневой папке проекта.

- Убедитесь, что скачали все нужные зависимости.
- Положите [Astrolabe.dll](https://github.com/azfdagg/4.8_patch/raw/main/Astrolabe.dll) and [mihoyonet.dll](https://github.com/azfdagg/4.8_patch/raw/main/mihoyonet.dll) в папку GenshinImpact_Data/Plugins/
- Скачайте ресурсы от 5.0 [Ресурсы](https://gitlab.com/YuukiPS/GC-Resources/-/archive/5.0/GC-Resources-5.0.zip), и киньте в папку с сервером, обозвав саму папку `resources`.
- Создайте config.json и установите следующие значения (я пока не разобрался как json поменять стандартный сорри): 
```json
{
  ...
  "server": {
    ...
    "game": {
      ...
      "useXorEncryption": true,
      ...
      "logPackets": "ALL",
      ...
      "gameOptions": {
        ...
        "sceneEntityLimit": 65535,
        ...
        "resinOptions": {
          ...
          "cap": 200,
          ...
        },
        ...
      },
      ...
      "visionOptions": [
        ...
        {
          "name": "VISION_LEVEL_LITTLE_REMOTE",
          "visionRange": 160,
          "gridWidth": 40
        },
        ...
      ]
    },
    "dispatch": {
      ...
      "encryptionKey": "w0CkFvgz0lq8bWtyhoSbkHVzWQyK5hRcyFVOFmSum0g=",
      "dispatchKey": "OgwWLBQEB/CnWVoJCKo+Uk7wFmUU/5boId9JKavdTcE=",
      ...
    },
    ...
  },
  ...
}
```
- Запустите сервер
- Удачи


## Что не работает:
- почти все

## Что вроде работает:
- Смена и выдача персонажей
- Вроде как инвентарь
- (с костылем) можно ходить по миру
- Если допилить выдачу openstate при входе в мир - или норм выдачу сохранение в БД, то и openstate будет работать. Сам openstate пока работает только на входе

