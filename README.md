# Calculadora • Android 9 ou superior

Instale Calculadora.apk e abra a Calculadora. Crie um PIN de 4 a 8 dígitos, toque em = e repita. Depois de bloquear, toque em AC, digite o PIN e toque em =. Na calculadora normal os dígitos ficam visíveis enquanto você digita. Escolha um PIN exclusivo. Após cinco erros há uma pausa de 30 segundos.

- Use + Apps para selecionar atalhos. Toque de novo para retirar. Segure um atalho na tela inicial para movê-lo para uma pasta. A busca da tela inicial inclui as pastas. Excluir uma pasta devolve seus atalhos à tela inicial.
- Chrome e Play Store usam o perfil em que a Calculadora está aberta. Se faltar o Chrome, o botão tenta abrir a página de instalação. Depois de instalar um app, volte e selecione-o em + Apps.
- Para uma segunda instalação independente, abra Perfis e leia a explicação. Se disponível, Configurar inicia o assistente do Android. A Calculadora será administradora somente do perfil de trabalho. Não é necessário criar o perfil para usar os atalhos.
- Abra a Calculadora marcada com uma maleta e configure um PIN próprio. Use a Play Store desse perfil se o dispositivo permitir. A disponibilidade da loja, da conta Google e dos aplicativos depende do fabricante e das políticas do dispositivo. Não há serviços Google incluídos no APK.
- O Android pode mostrar os aplicativos fora da calculadora e em Recentes. Use o bloqueio do perfil nas configurações do Android para proteger seus dados. A remoção do perfil de trabalho apaga os dados dele. Não remova um perfil existente para testar o aplicativo.

## Compilação

Linux com Java 21, Eclipse ECJ 3.38, SDK Android 35 e Build Tools 35. Defina BUILD_TOOLS como a pasta das ferramentas, ANDROID_JAR e ECJ como os caminhos dos respectivos JARs, KEYSTORE como o caminho de uma chave de teste nova e PASS como senha no ambiente. Na raiz do repositório, execute `bash projeto/build.sh`. Uma nova assinatura não atualiza uma instalação assinada com outra chave. A chave privada da compilação distribuída não está no ZIP.

Compilação e assinatura verificadas. Uso em aparelho e provisionamento de perfil ainda não testados.
