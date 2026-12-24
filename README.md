# Calculadora 3.0 para Android

[Baixar o APK de teste](https://github.com/brayantenani06-design/calculadora-launcher/raw/refs/heads/main/downloads/Calculadora.apk) · Android 9 ou superior e Android System WebView atualizado.

Abra a calculadora, escolha um PIN de 4 a 8 dígitos e confirme com **=** duas vezes. Quem atualizou pode usar o PIN anterior em **Entrar com PIN**. A entrada direta pelo visor também funciona, mas exibe os números. Toque em **Bloquear** para sair. Os conteúdos são locais e não têm recuperação por e-mail.

## Msgr

1. Instale a mesma versão nos dois aparelhos e abra o Msgr após desbloquear.
2. Em **Meu código público**, copie o código que começa por `npub1` e envie à pessoa por um canal de confiança.
3. No outro aparelho, toque em **+ Nova**, escolha um nome, cole o código e toque em **Conversar**. Confira os códigos antes de confiar no contato. O nome é apenas um apelido local.
4. Envie uma mensagem de texto. Mantenha o Msgr aberto para sincronizar e receber. Se perder a conexão, reabra a conversa com acesso à internet para enviar a fila.

O Msgr usa dados móveis ou Wi-Fi. Não usa SMS. Não há notificações em segundo plano, chamadas ou anexos. **Enviada** significa que ao menos um servidor aceitou a mensagem. A entrega posterior depende da retenção dos servidores públicos, sem garantia de entrega ou leitura. Há um limite de 150 eventos por consulta e o histórico pode ser incompleto.

As mensagens usam Nostr com envelopes NIP-59, criptografia NIP-44 e a biblioteca nostr-tools. Os servidores relay.primal.net, nos.lol e relay.damus.io podem observar metadados, incluindo IP, horário e identificadores públicos. O app pode autenticar a chave pública da sessão via NIP-42. Quem souber seu código pode te escrever. O histórico e a chave privada ficam no armazenamento local do WebView, sem criptografia adicional pelo PIN. Desinstalar ou apagar os dados pode eliminar a identidade e o histórico. Não use para conversas sensíveis.

## Ask Me

Digite um tema para ver resumos da Wikipédia em português e toque em **Ler mais** para ampliar. Cálculos simples com dois números funcionam localmente. O modo de pesquisa não é um modelo de IA.

Para respostas em conversa, abra **Configurar IA**, informe uma chave pessoal da API Gemini do Google e toque em **Aplicar e limpar conversa**. A chave fica em memória na sessão. A pergunta e até quatro pares recentes de perguntas e respostas são enviados ao Google. Pode haver custos e limites. Não divulgue a chave nem use dados sensíveis. Confira informações importantes nas fontes originais.

## Loja e Android x86 experimental

- A loja instala os miniapps locais Pares, Constelação, Pulso e Notas. Segure um miniapp para movê-lo ou removê-lo. Eles funcionam offline.
- Em **Android x86**, selecione **Foco** (temporizador), **Lista** (tarefas) ou ambos. Toque em **Instalar e iniciar**. O kit de APKs é baixado do GitHub, comparado com os dados incluídos e montado no disco virtual. Se o download do kit falhar, há cópia local.
- O v86 executa Android x86 4.4 no próprio dispositivo. O disco do sistema vem de i.copy.sh em blocos conferidos por SHA-256 e armazenados em cache. O primeiro uso pode consumir até 236 MiB de rede, mais o kit. Reserve bastante memória livre. A VM usa 512 MiB de RAM emulada, um disco de dados de 160 MiB em memória e recursos adicionais do WebView.
- Aguarde alguns minutos sem fechar o app. Após a inicialização, dispense as boas-vindas com **Enter** ou clique em **OK**. Abra a gaveta de apps. Arraste para mover o mouse e toque para clicar. Sair, bloquear ou girar o aparelho pode encerrar a sessão e descartar os dados da VM.
- Este Android antigo funciona em modo experimental e pode fechar por falta de memória. O sistema convidado fica sem rede. Não há Google Play Store, Chrome moderno, importação de APKs externos ou garantia de compatibilidade com jogos. Não insira contas ou dados pessoais.

## Código e testes

O pacote contém os componentes já compilados. Para gerar novamente o APK, use Linux, Java 21, ECJ 3.38, Android SDK e Build Tools 35. Defina BUILD_TOOLS, ANDROID_JAR, ECJ, KEYSTORE e PASS e execute `bash projeto/build.sh` na raiz. A chave de assinatura original não está no repositório.

- Msgr — execute `npm ci` em `msgr` e rode `bash build.sh` nessa pasta. O arquivo NOTICE.txt reúne as licenças.
- Kit Android — use o mesmo ambiente com e2fsprogs 1.47.2, gzip e uma senha de teste em PASS. Execute `bash guest/build.sh` a partir da raiz. Esse script gera uma chave temporária exclusiva para os apps convidados.
- Emulação — v86 0.5.494 sob BSD-2-Clause. SeaBIOS rel-1.16.2 com código-fonte em third_party, configuração e licenças em projeto/catalogo/vm. O disco de Android x86 não é redistribuído no APK. A configuração de boot em memória seleciona VESA e o disco de dados.
- Testes com Node 24, Playwright e Chromium em /usr/bin/chromium — `node tests/web.cjs` usa conexão simulada para o Msgr, Wikipédia real via curl e Gemini simulado. `node tests/vm.cjs DIRETORIO` usa os blocos do CD em cache no formato INICIO-FIM.iso.

O aplicativo ainda precisa de testes em aparelhos Android físicos. O modo Gemini não foi validado com uma credencial real.
