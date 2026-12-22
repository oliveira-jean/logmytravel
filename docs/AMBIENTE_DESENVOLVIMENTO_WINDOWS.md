# Log My Travel — Ambiente de Desenvolvimento Windows

**Documento:** Configuração técnica do ambiente de desenvolvimento
**Data da validação:** 22/12/2026
**Sistema operacional:** Windows 11 26H2
**Status:** Ambiente validado e operacional

---

## 1. Objetivo

Documentar as versões e configurações utilizadas no desenvolvimento do Log My Travel, permitindo reproduzir o ambiente em outro computador sem incompatibilidades entre Flutter, Dart, Java, Gradle e Android SDK.

## 2. Configuração validada

| Componente | Versão / Configuração |
|---|---|
| Sistema operacional | Windows 11 26H2 |
| Flutter | 3.47.8 Stable |
| Dart | 3.13.7 |
| Java | Eclipse Temurin JDK 21.0.13.1 LTS |
| Gradle | 8.14 |
| Android Gradle Plugin | 8.11.1 |
| Kotlin Gradle Plugin | 2.2.20 |
| Android SDK | 37.0.0 |
| Android SDK Platform | 34 e 36 |
| Android Build Tools | 35.0.0 |
| Android NDK | 28.2.13676358 |
| IDE | Visual Studio Code |
| Android IDE / SDK Manager | Android Studio |

## 3. Diretórios de instalação

### Flutter

```text
C:\Users\conta\flutter
```

### Java JDK 21

```text
C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot
```

### Android SDK

```text
C:\Users\conta\AppData\Local\Android\sdk
```

### Projeto

```text
C:\Users\conta\Projetos\logmytravel
```

**Observação:** os caminhos que contêm o nome de usuário deverão ser adaptados ao computador em que o ambiente for instalado.

## 4. Configuração do Flutter para utilizar Java 21

O Flutter deve utilizar explicitamente o JDK 21, evitando incompatibilidade com versões mais recentes do Java.

Comando utilizado:

```powershell
flutter config --jdk-dir="C:\Program Files\Eclipse Adoptium\jdk-21.0.13.10002-hotspot"
```

Verificação:

```powershell
flutter doctor -v
```

## 5. Instalação do Android NDK

Versão necessária:

```text
28.2.13676358
```

Diretório esperado:

```text
C:\Users\conta\AppData\Local\Android\sdk\ndk\28.2.13676358
```

Verificação:

```powershell
Test-Path "$env:LOCALAPPDATA\Android\sdk\ndk\28.2.13676358"
```

Resultado esperado:

```text
True
```

A instalação deve ser realizada pelo Android Studio:

1. Abrir Android Studio.
2. Acessar SDK Manager.
3. Abrir SDK Tools.
4. Marcar Show Package Details.
5. Selecionar NDK (Side by side).
6. Instalar a versão 28.2.13676358.

## 6. Procedimento para preparar outro computador

### Etapa 1 — Instalar ferramentas

Instalar:

- Git for Windows.
- Flutter SDK 3.47.8.
- Eclipse Temurin JDK 21.
- Android Studio.
- Android SDK.
- Android SDK Platforms 34 e 36.
- Android Build Tools 35.0.0.
- Android NDK 28.2.13676358.
- Visual Studio Code.

### Etapa 2 — Configurar variáveis e caminhos

Adicionar Flutter ao PATH e configurar o JDK utilizado pelo Flutter:

```powershell
flutter config --jdk-dir="CAMINHO_DO_JDK_21"
```

### Etapa 3 — Obter o projeto

```powershell
git clone URL_DO_REPOSITORIO
cd logmytravel
```

### Etapa 4 — Instalar dependências

```powershell
flutter pub get
```

**Importante:** não executar `flutter pub upgrade` automaticamente. O arquivo `pubspec.lock` deve ser preservado para manter as versões de dependências registradas no projeto.

### Etapa 5 — Validar o ambiente

```powershell
flutter doctor -v
flutter devices
```

### Etapa 6 — Executar o aplicativo

```powershell
flutter run
```

### Etapa 7 — Gerar APK de teste

```powershell
flutter build apk --debug
```

Arquivo gerado:

```text
build\app\outputs\flutter-apk\app-debug.apk
```

## 7. Resultado dos testes realizados

| Teste | Resultado |
|---|---|
| Flutter Doctor | Ferramentas identificadas; JDK 21 configurado |
| Dependências Flutter | Instaladas |
| Compilação Android APK Debug | Sucesso |
| Inicialização do aplicativo | Sucesso |
| Login Firebase | Sucesso |
| Carregamento do perfil | Sucesso |
| Lista de viagens | Sucesso |
| Navegação entre telas | Sucesso |
| Teste automatizado Flutter | Sucesso |
| Logout Firebase | Sucesso |

## 8. Observações técnicas importantes

1. O Gradle 8.14 e o Java 21 foram utilizados com sucesso.
2. O Flutter apresentou avisos de futura descontinuação do suporte às versões atuais do Gradle, Android Gradle Plugin e Kotlin. Não atualizar sem avaliar a compatibilidade conjunta.
3. O NDK 28.2.13676358 é necessário para a compilação atual.
4. O teste automatizado `test/widget_test.dart` foi atualizado para utilizar
   um GoRouter isolado, sem dependência de inicialização do Firebase.
   Resultado: `flutter test` executado com sucesso.
5. A compilação APK e os testes manuais do aplicativo foram concluídos com sucesso.

## 9. Segurança

Nunca versionar no GitHub:

- Arquivos de service account do Firebase.
- Chaves privadas.
- Senhas.
- Tokens de acesso.
- Credenciais de produção.

Manter esses arquivos fora do repositório e utilizar variáveis de ambiente ou armazenamento seguro.

---

**Log My Travel — Documentação do Ambiente de Desenvolvimento**

Documento de referência para reinstalação, manutenção e expansão do ambiente de desenvolvimento.,
