# Calculadora 5.1 BETA para Android

[Baixar o APK de teste](https://github.com/brayantenani06-design/calculadora-launcher/raw/refs/heads/main/downloads/Calculadora.apk) · Android 9 ou superior e Android System WebView atualizado.

Abra a calculadora, escolha um PIN de 4 a 8 dígitos e confirme com **=** duas vezes. Para entrar novamente, toque em **AC**, digite o PIN e toque em **=**. Os números ficam visíveis durante a digitação. A atualização mantém o PIN anterior. Toque em **Bloquear** para sair. Os conteúdos são locais e não têm recuperação por e-mail.

## Interface 5.1 BETA
Após o PIN, use Início, Jogos e Apps para filtrar a biblioteca. A barra lateral dá acesso aos atalhos. Em Android x86, use Pausar e Retomar durante a sessão. A emulação continua experimental com v86 e Android 4.4, sem Google Play instalado. A mudança visual não inclui o motor do BlueStacks.

O nome no celular é **Calculadora**. O fundo é preto e o teclado segue a ordem 1 a 9 com zero embaixo. O ícone adaptativo usa os quatro símbolos em círculos azuis. A interface com efeito de vidro é inspirada no iPhone e roda dentro da Calculadora no Android. Deslize para baixo na área inicial para buscar, deslize sobre o visor para apagar o último dígito ou use a barra inferior dos aplicativos para voltar ao início.

Prévias em navegador com dados de exemplo

<img src="../previews/calc.png" width="23%" alt="Calculadora"> <img src="../previews/pin.png" width="23%" alt="PIN"> <img src="../previews/home.png" width="23%" alt="Tela inicial"> <img src="../previews/store.png" width="23%" alt="Loja">

## Msgr

Seu número aparece na tela de conversas. O número Msgr do contato aparece no topo do chat e em cada mensagem recebida.

1. Instale a mesma versão nos dois aparelhos e abra o Msgr após desbloquear.
2. Abra **Meu número e código**. Para permitir que outras pessoas encontrem você, toque em **Ativar número** e aguarde a confirmação. Compartilhe o identificador de 12 dígitos. Ele não é seu telefone ou PIN. A ativação publica uma associação assinada entre o número e sua chave pública em servidores Nostr. Esse registro pode continuar público. Seu nome de contato fica no aparelho.
3. No outro aparelho, toque em **+ Nova** e informe um nome e o número. Toque em **Buscar ou conversar**. Aguarde a consulta e confira o código público completo com a pessoa por um canal de confiança. Toque no botão novamente para conversar. Os números são identificadores curtos e podem coincidir. Se a busca falhar, renove o cadastro ou use o código longo iniciado por `npub1`. O código longo funciona sem ativação.
4. Envie uma mensagem de texto. Mantenha o Msgr aberto para sincronizar e receber. Se perder a conexão, reabra a conversa com acesso à internet para enviar a fila.

O Msgr usa dados móveis ou Wi-Fi. Não usa SMS. Não há notificações em segundo plano, chamadas ou anexos. **Enviada** significa que ao menos um servidor aceitou a mensagem. A entrega posterior depende da retenção dos servidores públicos, sem garantia de entrega ou leitura. Há um limite de 150 eventos por consulta e o histórico pode ser incompleto.

As mensagens usam Nostr com envelopes NIP-59, criptografia NIP-44 e a biblioteca nostr-tools. Os servidores relay.primal.net, nos.lol e relay.damus.io podem observar metadados, incluindo IP, horário e identificadores públicos. O app pode autenticar a chave pública da sessão via NIP-42. Quem souber seu código pode te escrever. O histórico e a chave privada ficam no armazenamento local do WebView, sem criptografia adicional pelo PIN. Desinstalar ou apagar os dados pode eliminar a identidade e o histórico. Não use para conversas sensíveis.

## Ask Me

Digite um tema para ver resumos da Wikipédia em português e toque em **Ler mais** para ampliar. Cálculos simples com dois números funcionam localmente. O modo de pesquisa não é um modelo de IA.

Para respostas em conversa, abra **Configurar IA**, informe uma chave pessoal da API Gemini do Google e toque em **Aplicar e limpar conversa**. A chave fica em memória na sessão. A pergunta e até quatro pares recentes de perguntas e respostas são enviados ao Google. Pode haver custos e limites. Não divulgue a chave nem use dados sensíveis. Confira informações importantes nas fontes originais.

## Loja interna

Entre com o PIN, abra **Loja**, escolha **Baixar** e depois **Abrir**. Campo minado, Ateliê, Meu dia, Sequência, Intervalo e Conversor são miniapps web baixados do GitHub. Funcionam offline depois da instalação, sem iniciar o Android x86. A sincronização e os downloads enviam requisições ao GitHub. O app verifica a assinatura do catálogo e o SHA-256 de cada arquivo.

**Google Play · site** abre o catálogo oficial dentro da Calculadora. Digite um termo antes de tocar para pesquisar. O Google recebe a consulta. A janela restringe a navegação a play.google.com e não oferece login ou instalação de APKs dentro da Calculadora.

Para publicar novas versões dos miniapps, atualize loja/apps.json, crie arquivos ID-VERSÃO.html e execute `python3 loja/publish.py REVISAO CAMINHO_DA_CHAVE` na raiz com a chave privada original fora do Git. Aumente a revisão a cada publicação. Teste com `node tests/store.cjs`.

## Conteúdo incluído e Android x86 experimental

- A loja instala os miniapps locais Pares, Constelação, Pulso e Notas. Segure um miniapp para movê-lo ou removê-lo. Eles funcionam offline.
- Em **Android x86**, selecione **Foco** (temporizador), **Lista** (tarefas) ou ambos. Toque em **Instalar e iniciar**. O kit de APKs é baixado do GitHub, comparado com os dados incluídos e montado no disco virtual. Se o download do kit falhar, há cópia local.
- O v86 executa Android x86 4.4 no próprio dispositivo. O disco do sistema vem de i.copy.sh em blocos conferidos por SHA-256 e armazenados em cache. O primeiro uso pode consumir até 236 MiB de rede, mais o kit. Reserve bastante memória livre. A VM usa 512 MiB de RAM emulada, um disco de dados de 160 MiB em memória e recursos adicionais do WebView.
- Aguarde alguns minutos sem fechar o app. Após a inicialização, dispense as boas-vindas com **Enter** ou clique em **OK**. Abra a gaveta de apps. Arraste para mover o mouse e toque para clicar. Toque em **Tela cheia** abaixo da imagem para ampliar o Android 4.4. Gire o celular na horizontal para aproveitar melhor o espaço. Toque em **Sair da tela cheia** ou use Voltar uma vez para restaurar os controles sem fechar o emulador. Sair do app ou bloquear encerra a sessão e descarta os dados da VM.
- Este Android antigo funciona em modo experimental e pode fechar por falta de memória. O sistema convidado fica sem rede. Não há Google Play Store, Chrome moderno, importação de APKs externos ou garantia de compatibilidade com jogos. Não insira contas ou dados pessoais.

## Código e testes

O pacote contém os componentes já compilados. Para gerar novamente o APK, use Linux, Java 21, ECJ 3.38, Android SDK e Build Tools 35. Defina BUILD_TOOLS, ANDROID_JAR, ECJ, KEYSTORE e PASS e execute `bash projeto/build.sh` na raiz. A chave de assinatura original não está no repositório.

- Msgr — execute `npm ci` em `msgr` e rode `bash build.sh` nessa pasta. O arquivo NOTICE.txt reúne as licenças.
- Kit Android — use o mesmo ambiente com e2fsprogs 1.47.2, gzip e uma senha de teste em PASS. Execute `bash guest/build.sh` a partir da raiz. Esse script gera uma chave temporária exclusiva para os apps convidados.
- Emulação — v86 0.5.494 sob BSD-2-Clause. SeaBIOS rel-1.16.2 com código-fonte em third_party, configuração e licenças em projeto/catalogo/vm. O disco de Android x86 não é redistribuído no APK. A configuração de boot em memória seleciona VESA e o disco de dados.
- Testes com Node 24, Playwright e Chromium em /usr/bin/chromium — `node tests/glass.cjs` abre as cinco telas com dados de teste. `node tests/web.cjs` usa conexão simulada para o Msgr, Wikipédia real via curl e Gemini simulado. `node tests/vm.cjs DIRETORIO` usa os blocos do CD em cache no formato INICIO-FIM.iso.

O aplicativo ainda precisa de testes em aparelhos Android físicos. O modo Gemini não foi validado com uma credencial real.
