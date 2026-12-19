# PokeGio Overlay · 0.1.0 de teste

Aplicativo independente para testar a posição de um guia flutuante sobre o PokeMMO em paisagem. Requer Android 8 ou mais recente, suporte a sobreposição e permissão para exibir sobre outros apps. Não inclui o banco de dados do PokeGio. Não usa internet, leitura da tela, acessibilidade ou automação de comandos.

## Teste rápido

1. Instale o APK da prévia e abra **PokeGio Overlay**. Autorize **Exibir sobre outros apps** e volte. A notificação é opcional e oferece controles rápidos.
2. Escolha **Exploração** ou **Batalha**. Use **Testar aqui** para conferir o contador de toques ou **Ativar e abrir PokeMMO** para jogar.
3. Toque em **≡** para acessar **Guia** ou **Mapa**. A moldura verde indica exploração, a amarela indica batalha. O menu recolhe sozinho após alguns segundos.
4. Use **Back** e **Next**. Toque na área de informação ou em **+** para ampliar. **−** volta ao botão. O mapa é um esquema de demonstração de Sootopolis. Os quadrados destacam o Centro, o canal e o Ginásio.
5. Segure **≡** para trocar de perfil quando entrar ou sair de batalha. A troca é manual. Arraste o botão ou o balão para reposicionar dentro dos limites reservados.
6. Para desligar, use a notificação ou volte ao painel do app. O overlay se oculta em retrato e no painel e pode aparecer sobre qualquer outro aplicativo em paisagem enquanto estiver ligado.

## Limitações

Os limites são estimativas tiradas de dois layouts, uma cidade e uma batalha de horda. As áreas reais variam com o aparelho, recortes de câmera, densidade, escala da interface e outros menus. Recolha o balão antes de mudar de cena. Se o jogo bloquear sobreposições, o app não tenta contornar a restrição. A assinatura de teste é gerada a cada compilação. Remova a versão de teste anterior antes de instalar outra compilação. O pacote de teste é separado e não substitui o aplicativo principal.

## Compilação

No Linux, use o JDK 17, Android Platform 35 e Build Tools 35.0.0. Configure ANDROID_HOME e execute `bash build-android.sh`. O script verifica a geometria, empacota e assina o aplicativo, verifica a assinatura e produz um SHA-256 em `dist`. As chaves de teste são efêmeras e não são publicadas.
