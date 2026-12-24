# Calculadora • Miniapps locais

[Baixar o APK de teste para Android 9 ou superior](https://github.com/brayantenani06-design/calculadora-launcher/raw/refs/heads/main/downloads/Calculadora.apk)

A versão 2 roda quatro miniapps HTML no Android System WebView. Não inclui Android virtual, instalação de APKs, Google Play, Chrome ou acesso remoto.

1. Crie e confirme um PIN de 4 a 8 dígitos usando a tecla de igual. Se atualizou a primeira versão, use o PIN anterior.
2. Toque em **Entrar com PIN**, digite os números e toque em **=**. O atalho antigo de digitar o PIN diretamente na calculadora ainda funciona, mas exibe os números.
3. Abra a **Loja** e instale Pares, Constelação, Pulso ou Notas. Toque em **Abrir** para usar o miniapp sem sair da calculadora.
4. Segure um item para mover ou desinstalar. A busca na tela inicial inclui pastas. Use **Bloquear** para sair.

A versão 2 substitui os atalhos do aparelho e remove a criação de perfis de trabalho. Atualizar não apaga um perfil existente. A versão anterior permanece na tag v1.0.0.

O GitHub recebe a solicitação do arquivo escolhido. Se não houver conexão ou o conteúdo diferir da cópia incluída no APK, o app instala a cópia local. O PIN restringe o acesso pela interface. As notas não têm criptografia adicional.

Miniapps testados no Chromium. APK assinado e verificado, ainda sem validação em dispositivo físico.

## Compilação

Linux com Java 21, Eclipse ECJ 3.38, SDK Android 35 e Build Tools 35. Defina BUILD_TOOLS como a pasta das ferramentas, ANDROID_JAR e ECJ como os caminhos dos respectivos JARs, KEYSTORE como o caminho de uma chave de teste nova e PASS como senha no ambiente. Execute bash build.sh. Uma nova assinatura não atualiza uma instalação assinada com outra chave. A chave privada da compilação distribuída não está no ZIP.
