# RichX

Custom Rich Presence para Discord, feito em Android com Jetpack Compose.

## O que ele faz

- Conecta na sua conta do Discord e aplica um Rich Presence personalizado.
- Presets com atividade, detalhes, estado, tempo decorrido, imagens (assets), botões e **custom status** opcional.
- Múltiplas contas conectadas ao mesmo tempo, com troca instantânea de qual conta recebe a presença.
- Ativar, parar, aplicar e editar presets em tempo real.
- Serviço em primeiro plano para manter a conexão viva em segundo plano.
- Interface preta com desfoque no estilo Apple Music, cartões de identidade e inclinação 3D suave pelos sensores do celular.

## Como conectar

1. Abra o Discord no navegador e faça login.
2. DevTools (F12) → Network → recarregue a página.
3. Abra uma requisição para `discord.com/api` e copie o header `Authorization`.
4. No RichX, vá em **Contas → +** e cole o token.

O token fica salvo apenas no armazenamento privado do app.

## Build

O build é feito pelo GitHub Actions a cada push em `main`:

- Workflow: `.github/workflows/build.yml`
- APK: artefato `RichX-apk` e release `latest` (`RichX.apk`)

Localmente, com JDK 17 e Gradle 8.10+:

```bash
gradle :app:assembleDebug
```

## Avisos

- Automação de conta de usuário pode contrariar os Termos de Serviço do Discord. Use com consciência.
- Imagens do Rich Presence precisam de um Application ID com assets enviadas no Discord Developer Portal.
- Botões só aparecem quando o Discord decide renderizá-los para a atividade.
