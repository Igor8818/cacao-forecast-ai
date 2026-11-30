# Guia Prático do Aplicativo — CacauForecast IA

**Para quem é este guia:** produtores, encarregados de fazenda, técnicos de campo e gestores do cacau.  
Este documento explica, sem termos de informática, o que o aplicativo **CacauForecast IA** faz na prática e como ele ajuda a planejar a safra, controlar doenças e evitar prejuízos na roça.

---

## 1. O que é o CacauForecast IA e por que usar na fazenda?

O **CacauForecast IA** é um caderno de campo inteligente no celular que funciona **100% sem internet** no meio da lavoura.  
Com apenas algumas fotos de árvores representativas da roça, o celular conta os frutos de cacau, separa o que está sadio do que está doente e calcula quanto a propriedade deve colher.

Na rotina da fazenda, ele responde a 4 decisões importantes antes mesmo de começar a colheita:
1. **Prever quanto cacau vai dar:** calcula a produção esperada em **arrobas (`@`)**, **quilos (`kg`)** e **sacas de 60 kg**, tanto por roça quanto da fazenda inteira.
2. **Organizar mão de obra e transporte:** sabendo quantas sacas vêm por aí em cada quadra, fica fácil dimensionar quantos trabalhadores chamar para a colheita, quebra e secagem na barcaça.
3. **Combater doenças no lugar certo:** mostra exatamente qual roça está perdendo mais frutos por **Podridão Parda**, **Vassoura-de-Bruxa** ou **Monilíase**, ajudando a direcionar poda, limpeza e aplicação de adubo ou fungicida só onde precisa.
4. **Vender com mais segurança:** permite simular o valor estimado da safra conforme o preço da arroba do dia, descontando os frutos perdidos por doença para ninguém negociar venda antecipada contando com cacau podre.

---

## 2. Como o aplicativo faz a conta da safra (de forma simples)

Quando o técnico cadastra uma roça (quadra), ele informa apenas **4 dados** que já fazem parte do dia a dia da lavoura:
- **Tamanho da roça (Área em hectares):** por exemplo, `3 hectares`.
- **Quantos pés de cacau existem na roça:** por exemplo, `2.500 pés`. *(Se o produtor não souber o número exato, o próprio aplicativo ajuda a estimar pelo tamanho da roça e pelo espaçamento entre as árvores.)*
- **Quantos frutos dão 1 arroba (`15 kg` secos):** por exemplo, `250 frutos/@` para clones CEPEC, `220` para CCN-51 ou `300` para cacau comum.
- **Quantas árvores serão fotografadas na vistoria:** o recomendado são `20` árvores espalhadas pela roça.

### Um exemplo fácil da conta (regra de três)
Imagine a quadra **Topo do Morro** com **2.500 pés**, rendimento de **300 frutos por arroba** e uma vistoria com **20 árvores fotografadas**:
- Suponha que, nas 20 fotos, o aplicativo contou **200 frutos** ao todo: isso dá uma média de **10 frutos por árvore** (`200 ÷ 20`).
- Multiplicando essa média pelos **2.500 pés** da roça inteira, estima-se **25.000 frutos** na quadra.
- Dividindo pelos **300 frutos por arroba**, a produção prevista é de **`83,3 arrobas`** (cerca de **`21 sacas de 60 kg`**).
- Dividindo pelos **3 hectares**, a produtividade da quadra é de **`27,8 arrobas por hectare`**.

### Diferença entre "Só Cacau Bom" e "Tudo no Pé"
Nos relatórios, há um botão simples para alternar entre duas visões:
- **Só Cacau Bom (recomendado para venda e colheita):** faz a conta usando **apenas os frutos sadios**. Mostra o que realmente vai render amêndoa boa para vender e pagar mão de obra.
- **Tudo no Pé:** soma **frutos sadios + doentes**. Mostra a carga total que a árvore produziu e permite enxergar quanto se deixou de colher por causa das doenças.

### Proteção para nunca bagunçar relatórios antigos
Toda vistoria concluída guarda uma cópia fechada dos dados daquele mês. Se no ano seguinte o produtor plantar novas mudas ou mudar o rendimento da roça no cadastro, os relatórios antigos continuam preservando os números reais daquela época. Além disso, se uma roça for vistoriada duas vezes no mesmo mês, o relatório mensal pega automaticamente a medição mais recente para não somar a área duas vezes.

---

## 3. Como funciona a leitura dos frutos por foto

Mesmo sem sinal de telefone ou internet no meio do cacauzal, o aplicativo faz tudo dentro do próprio aparelho:

1. **Caminhada em zigue-zague:** o trabalhador caminha pela roça tirando 1 foto frontal do tronco e copa baixa (~1,5 metro de distância) em cada árvore sorteada.
2. **Contagem automática e identificação de doenças:** em poucos segundos após a foto, o aplicativo marca cada fruto na imagem por cor:
   - **Verde (`Sadio`):** fruto bom, pronto para entrar na colheita;
   - **Laranja (`Podridão Parda`):** fruto com mancha escura/apodrecida;
   - **Vermelho (`Vassoura-de-Bruxa`):** fruto seco/empedrado ("morango" ou "cenoura");
   - **Roxo (`Monilíase`):** mancha esbranquiçada suspeita — basta encontrar **1 único fruto suspeito** para o aplicativo acender um **Alerta Quarentenário** vermelho pedindo isolamento da área e aviso imediato à CEPLAC / defesa sanitária.
3. **O trabalhador sempre tem a palavra final:** na tela de revisão logo após a foto, basta tocar em cima de qualquer marcação colorida para corrigir se quiser, ou usar os botões de **`+`** e **`-`**, além de poder ocultar as marcações com um toque para enxergar o fruto limpo na foto.
4. **Pode parar no meio da roça sem perder nada:** se chover ou a bateria estiver acabando na árvore 12 de 20, é só voltar e tocar em **"Salvar rascunho e sair"**. Quando voltar outro dia ou trocar de bateria, o botão **"Retomar"** continua da árvore 13 exatamente de onde parou.
5. **Dica para testes em escritório/reunião:** caso queira testar fotos de cacau fora da roça, salve as imagens reais no celular e importe pelo botão **`Galeria`** na câmera. Evite apontar o celular para a tela do computador, pois o reflexo do monitor atrapalha a leitura das manchas.

---

## 4. Passo a Passo das Funções do Aplicativo

O aplicativo tem **3 botões principais** na barra de baixo da tela, pensados para serem simples até para quem tem pouca prática com celular:

### A) `Fazendas` — Cadastrar roças e anotar a Colheita Real
- **Cadastro:** crie a fazenda e cadastre cada roça/quadra com área, número de pés, frutos por arroba e meta de fotos.
- **Botão `Histórico` (Anotar quanto deu de verdade na barcaça):**
  - No dia das fotos, o fruto ainda está no pé — então o app calcula uma **previsão**.
  - Semanas depois, quando o cacau dessa roça for colhido, fermentado, seco e pesado em arrobas, basta abrir a roça -> tocar em **`Histórico`** -> tocar em **`+ Informar Produção Real (@)`** e digitar quantas arrobas realmente deu.
  - O aplicativo compara na hora o **Previsto vs. Real** e calcula a diferença para ajudar a calibrar as próximas safras.

### B) `Amostrar` — Tirar as fotos na roça
- Escolha a fazenda e toque na roça desejada -> **`Iniciar Amostragem`**.
- Tire as fotos das árvores até completar a meta (por exemplo, `20 de 20`), conferindo cada uma na tela de revisão.
- Enquanto você caminha, as fotos temporárias ajudam na conferência e são limpas automaticamente ao finalizar a roça, não enchendo a memória do celular.

### C) `Relatórios` — Ver os resultados e mandar no WhatsApp
Esta área tem **3 abas** claras no topo da tela:

1. **`Resumo` (Visão direta para tomada de decisão):**
   - **Quanto vai colher?** Mostra em destaque as **arrobas**, o equivalente em **sacas de 60 kg** e **quilos secos**, além do rendimento médio (`@/ha`) e da perda com doenças (`%`).
   - **Minhas Roças — Saúde e Ação:** avisa em uma frase direta onde agir primeiro (qual roça teve mais perda) e lista as quadras com barra de comparação e o atalho **`Lançar colheita real →`**. Quem quiser ver os detalhes e orientações de manejo de cada doença pode abrir com um toque em **"Ver contagem por doença e manejo"**.
   - **Valor Estimado em R$:** basta digitar o **preço da arroba hoje (`R$`)** para ver na hora quanto vale a colheita boa e quanto dinheiro está se perdendo com doenças.
   - **Botão verde principal:** **`Enviar Relatório PDF no WhatsApp`** para mandar o documento pronto direto no WhatsApp do gerente ou dono da fazenda.

2. **`Parcial` (Tabela completa por roça + PDF e planilha):**
   - Permite escolher a **Fazenda**, o **Período** (um mês específico ou todo o período) e **Todas as Quadras** ou uma quadra só.
   - Mostra o foco prioritário de doenças, os indicadores compactos e a tabela oficial com todas as roças (`Área`, `Nº de pés`, `Produção`, `Produtividade`, `Perdas` e situação: *Controlado*, *Atenção* ou *Crítico*), com aviso explicativo no rodapé e botões para **PDF no WhatsApp** ou **Planilha (Excel)**.

3. **`Cumulativo` (Evolução ao longo dos meses — Antes e Depois do Manejo):**
   - Escolha **1 fazenda** e **1 roça** para enxergar o gráfico comparando a **Produção Prevista** contra a **Produção Real** colhida mês a mês.
   - Ajuda a comprovar se as ações na roça (poda, adubação, fungicida) reduziram as perdas nas colheitas seguintes, também com envio em **PDF**.

### D) Cópia de Segurança e Fazenda Modelo para Testes
No ícone de **nuvem** no canto superior direito da tela inicial:
- **Salvar Cópia no Aparelho / Cartão de Memória** ou **Enviar para Nuvem / WhatsApp:** guarda todas as fazendas, vistorias e colheitas reais em um arquivo único de segurança. Se trocar de celular, o app confere se o arquivo está perfeito antes de restaurar tudo.
- **Modo Apresentação (`Carregar Fazenda "Sempre Viva"`):** cria com 1 toque uma fazenda de exemplo (`Topo do Morro`, `Jatium` e `Peroto do Rio`) com 6 meses de histórico para demonstrar gráficos e relatórios em reuniões, sem apagar nenhum dado verdadeiro do produtor.

---

## 5. Lista Simples para Validar o Aplicativo na Fazenda

Use este roteiro rápido para conferir todas as funções funcionando juntas:

- [ ] **1. Carregar exemplo ou cadastrar fazenda:** abrir a nuvem no topo e carregar a fazenda modelo **"Sempre Viva"** (ou cadastrar uma fazenda real e suas roças).
- [ ] **2. Testar sem internet (Modo Avião):** desligar Wi-Fi e dados móveis do celular, abrir **`Amostrar`**, fotografar cacau ou selecionar fotos pela **`Galeria`** e conferir as caixas coloridas por doença.
- [ ] **3. Conferir ajuste manual e rascunho:** tocar numa caixa para corrigir um fruto, voltar e testar **"Salvar rascunho e sair"**, depois tocar em **"Retomar"** para confirmar que nada se perdeu.
- [ ] **4. Alternar entre "Só Cacau Bom" e "Tudo no Pé":** abrir **`Relatórios` -> `Resumo`** e ver os números mudando entre cacau aproveitável e carga total da árvore.
- [ ] **5. Simular preço em R$ e mandar PDF no WhatsApp:** digitar o valor da arroba no **`Resumo`** e clicar em **`Enviar Relatório PDF no WhatsApp`** para receber o documento no celular.
- [ ] **6. Lançar Colheita Real e ver evolução:** entrar no **`Histórico`** de uma roça, informar um peso real colhido e conferir o gráfico de comparação na aba **`Cumulativo`**.
- [ ] **7. Testar Cópia de Segurança:** salvar uma cópia no aparelho ou compartilhar no WhatsApp/Drive pelo ícone da nuvem.
