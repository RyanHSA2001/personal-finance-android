# PersonalControl Android

Aplicativo Android 100% nativo do **PersonalControl**, construído com **Kotlin + Jetpack Compose + Material 3 + Jetpack Glance**.

## Recursos da Fase 1
- **Autenticação segura:** login com JWT + refresh token opaco via `X-Client-Type: mobile`, salvo com `EncryptedSharedPreferences` e renovação automática transparente (`OkHttp Authenticator`).
- **5 abas principais:** Início (Dashboard), Extrato, Metas & Streak Diário, Cartões e Contas.
- **Lançamento rápido (`+`):** suporta Despesa, Receita e Cartão de crédito (com parcelamento), chips de categoria em 1 toque e memorização da última conta/cartão utilizado.
- **Widget na tela inicial (Jetpack Glance):** exibe o Streak Diário, gasto de hoje e botão `+` que abre o lançamento rápido diretamente.

## Como abrir no Android Studio
1. Abra o **Android Studio** e clique em **Open**.
2. Selecione a pasta `c:\personal-control\personal-finance-android`.
3. Aguarde o Gradle Sync concluir e clique em **Run** em um emulador ou dispositivo físico.

## Alterar URL da API (Produção vs Local)
Por padrão, o app aponta para `https://personalcontrol.cloud/` em `app/build.gradle.kts` (`API_BASE_URL`).
Para testar contra a API rodando localmente na máquina, altere para `http://10.0.2.2:5168/` (endereço do host visto pelo emulador Android).
