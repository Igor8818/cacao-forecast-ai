# Manual Executivo e Guia de Uso — CacauForecast IA

Este documento apresenta a visão geral, a lógica agronômica e matemática, o funcionamento da Inteligência Artificial embarcada e o guia prático de operação do aplicativo **CacauForecast IA** para validação técnica e uso em campo.

---

## 1. Visão Geral e Propósito

O **CacauForecast IA** é um aplicativo Android **100% offline** desenvolvido para estimar a safra de cacau e monitorar a incidência de doenças diretamente nas roças/quadras, atendendo integralmente ao fluxograma de concepção do projeto (`CacaoForecastAI_Concepção-02`).

Principais entregas operacionais:
- **Funcionamento sem internet em campo:** captura fotos das árvores, executa a detecção por visão computacional no próprio celular e grava os dados em banco SQLite local.
- **Planejamento antecipado:** projeta o volume colhível em **arrobas (`@`)**, **quilos (`kg`)** e **sacas de 60 kg** para dimensionar equipe de colheita/quebra, logística e comercialização antecipada.
- **Manejo fitossanitário direcionado:** separa os frutos sadios dos doentes (*Podridão Parda*, *Monilíase* e *Vassoura de Bruxa*), calcula perdas percentuais por quadra e destaca o foco prioritário de tratamento.
- **Fechamento de ciclo (Estimado vs. Real):** permite registrar a **Produção Real (`@`)** após a colheita/secagem para acompanhar a evolução histórica da lavoura e calibrar o rendimento (`FA`) de cada quadra.

---

## 2. Lógica Agronômica e Matemática

### 2.1. Parâmetros da Roça / Quadra
Cada propriedade (**Fazenda**) é dividida em unidades produtivas homogêneas (**Roças / Quadras**), cada qual configurada com 4 parâmetros agronômicos:
- **`A` — Área (`ha`):** área plantada da quadra em hectares (ex.: `3,0 ha`).
- **`NPT` — Número de Plantas Total:** quantidade total de cacaueiros produtivos na quadra (ex.: `2.500` plantas). Caso o produtor não tenha a contagem exata, o app oferece uma calculadora automática pelo espaçamento (`3×3 m`, `3×2,5 m`, `Cabruca`).
- **`FA` — Frutos por Arroba:** quantidade de frutos necessários para render `1 @` (`15 kg`) de amêndoa seca, com atalhos rápidos por material genético (`CCN-51 ≈ 220` • `Clones CEPEC ≈ 250` • `Comum ≈ 290 a 300`).
- **`NPF` — Meta de Fotos / Plantas Amostradas:** número de árvores representativas fotografadas em zigue-zague na quadra (padrão recomendado: `20` plantas).

### 2.2. Contadores da Amostragem e Fórmulas Oficiais
Ao concluir a amostragem das `NPF` plantas, o app consolida:
- **`NFS`:** Número de Frutos **Sadios** contados na amostra;
- **`NFD`:** Número de Frutos **Doentes** contados na amostra (*Podridão Parda + Monilíase + Vassoura de Bruxa*);
- **`NFT`:** Número de Frutos **Total** (`NFS + NFD`).

Com base nesses contadores, o sistema aplica as equações do projeto:
- **Produção Potencial Bruta (`NFT`):** `Produção Bruta (@) = ((NFT / NPF) × NPT) / FA`
- **Produção Líquida Sadia (`NFS`):** `Produção Líquida (@) = ((NFS / NPF) × NPT) / FA`
- **Produtividade (`@/ha`):** `Produtividade = Produção / A`
- **Índice de Perdas (`%`):** `Perdas (%) = (NFD / NFT) × 100`

> **Por que oferecer `Potencial Bruto (NFT)` e `Líquida Sadia (NFS)`?**  
> A visão `NFT` calcula a carga biológica total presente nas árvores, fiel à equação literal do diagrama. Já a visão `NFS` desconta os frutos comprometidos por doenças para informar o volume efetivamente aproveitável — evitando vendas antecipadas acima da capacidade real ou sub/superdimensionamento de mão de obra na colheita.

### 2.3. Regras de Integridade e Consolidação dos Dados
- **Snapshot histórico imutável:** toda avaliação concluída congela os valores de `A`, `NPT`, `FA` e `NPF` vigentes naquela data. Alterações futuras no cadastro (ex.: replantio de pés ou ajuste de `FA`) nunca distorcem relatórios passados.
- **Consolidação no Relatório Parcial:** se uma mesma quadra for avaliada mais de uma vez dentro do mesmo mês, o **Relatório Parcial** considera apenas a **avaliação concluída mais recente** do período, impedindo duplicação artificial de área (`ha`) ou de pés (`NPT`) nos totais da fazenda.
- **Série completa no Relatório Cumulativo:** o **Relatório Cumulativo** exibe **todas** as avaliações em linha do tempo para comparar a curva **Estimada (`@`)** contra a **Real (`@`)** após intervenções de manejo (podas, fungicidas, adubação).
- **Limpeza automática de imagens temporárias:** durante a amostragem, as fotos ficam em armazenamento privado temporário para permitir revisão e retomada de rascunho; após a conclusão da quadra, os arquivos pesados são limpos, mantendo no banco apenas as contagens e indicadores auditados.

---

## 3. Como Funciona a Inteligência Artificial Embarcada

O motor de visão computacional roda localmente na CPU do smartphone (via TensorFlow Lite / XNNPACK), sem depender de conexão com a nuvem:

1. **Estágio 1 — Execução Paralela dos 2 Modelos (`detector.tflite` + `detector_doenca.tflite`):**
   - O **1º modelo** (`detector.tflite`, YOLOv8) localiza os frutos visíveis no tronco e na copa baixa.
   - O **2º modelo** (`detector_doenca.tflite`, YOLO11n) classifica as lesões e estágios sanitários.
   - Em celulares octa-core, ambos os modelos executam em paralelo sobre o mesmo buffer de entrada `640×640` sem alocação extra de memória, reduzindo a espera pós-foto em campo.
2. **Estágio 2 — Fusão Geométrica e Mosaico `2×2` Adaptativo:**
   - Os resultados dos dois modelos são cruzados por sobreposição geométrica (`IoU`) com suporte de análise colorimétrica em recorte.
   - Conforme o orçamento de latência do aparelho, frutos sadios pequenos/médios podem ser reavaliados em quadrantes ampliados de alta resolução (mosaico `2×2`) para não deixar passar lesões iniciais.
3. **Classes Monitoradas e Semáforo Fitossanitário:**
   - **Sadio (`S`):** fruto aproveitável para colheita.
   - **Podridão Parda (`PP`):** manchas escurecidas necróticas; gera recomendação de remoção de frutos infectados, poda de ventilação e controle químico quando aplicável.
   - **Vassoura de Bruxa (`VB`):** frutos mumificados/petrificados ("morango/cenoura"); orienta retirada sanitária e quebra do ciclo de inóculo.
   - **Monilíase (`MO`):** lesões esbranquiçadas pulverulentas. A detecção de sequer **1 fruto suspeito** aciona um **Alerta Quarentenário** imediato no painel e no relatório PDF, recomendando isolamento e notificação à CEPLAC / defesa agropecuária.
4. **Auditoria Humana e Boas Práticas de Captura:**
   - Na tela de **Revisão**, o técnico pode ocultar/exibir as marcações (ícone de olho), tocar diretamente sobre qualquer caixa para corrigir a classe (`Sadio → P. Parda → Monil. → Vassoura → Remover`) ou ajustar as contagens pelos botões `-` / `+`.
   - Para testes em escritório/reunião, salve fotos reais de campo no aparelho e utilize o botão **`Galeria`**: fotografar telas de computador/monitor gera reflexo e grade de pixels (*moiré*) que distorcem a textura da casca.

---

## 4. Guia Intuitivo das Telas e Funcionalidades

### 4.1. Aba `Fazendas` — Cadastro e Histórico Pós-Colheita
- **Criar Fazenda (`+`):** informe o nome da fazenda (município e responsável são opcionais).
- **Adicionar Roça / Quadra:** preencha Nome, `Área (ha)`, `Total de Plantas (NPT)`, `Frutos/@ (FA)` e `Meta de Fotos (NPF)`.
- **Botão `Histórico` (Lançamento da Produção Real):** responde diretamente ao ponto *"Produção Real??? Como/quando Adicionar?"* do fluxograma. Semanas após a amostragem, quando a quadra for colhida, fermentada, seca e pesada em arrobas, basta abrir **`Histórico`** (ou tocar na linha da quadra dentro de `Relatórios`), clicar em **`+ Informar Produção Real (@)`** e salvar o peso colhido. O app calcula automaticamente a diferença (`@`) e o erro relativo (`%`).

### 4.2. Aba `Amostrar` — Coleta Guiada em Campo
1. Selecione a Fazenda e toque na quadra desejada -> **`Iniciar Amostragem`**.
2. Caminhe em **zigue-zague** pela quadra mantendo cerca de `1,5 m` de distância do tronco/copa baixa em cada árvore (`Planta 01/NPF` até `NPF/NPF`). Use zoom (`1x / 2x / 3x`), lanterna ou o botão **`Galeria`** quando necessário.
3. Revise a análise da IA na tela seguinte e toque em **`Próxima`** até concluir todas as plantas.
4. **Pausa segura (Rascunho):** se precisar interromper a caminhada ou a bateria estiver baixa, toque em Voltar -> **`Salvar rascunho e sair`**. Ao reabrir a aba `Amostrar`, toque em **`Retomar`** exatamente da planta onde parou.

### 4.3. Aba `Relatórios` — Gestão, Painel da Safra e Envio Oficial
A aba reúne três visões integradas:

1. **Sub-aba `Parcial`** *(1 fazenda • 1 ou mais quadras)*:
   - Filtros por **Fazenda**, **Período** (`Todo Período` ou `Mês/Ano`) e **Quadras** (`Todas as Quadras` ou específica), além do seletor **`Líquida Sadia (NFS)`** vs. **`Potencial Bruto (NFT)`**.
   - Exibe o card de **Foco Prioritário**, tabela com as colunas oficiais (`Roça`, `Área (ha)`, `Npla`, `Prod. (@)`, `Produt. (@/ha)`, `Perdas (%)`), classificação sanitária (**Controlado** `< 10%`, **Atenção** `10%–19,9%`, **Crítico** `>= 20%`, **Alerta Quarentenário** para Monilíase) e **Disclaimer** no rodapé.
   - Botões diretos para **`Enviar Relatório PDF no WhatsApp`** e exportar **`Planilha (.csv)`**.

2. **Sub-aba `Cumulativo`** *(1 fazenda e 1 quadra)*:
   - Gráfico temporal comparando **Produção Estimada (`@`)** vs. **Produção Real (`@`)** ao longo das colheitas, comprovando a evolução do manejo e a acurácia das previsões, com exportação em **PDF**.

3. **Sub-aba `Painel`** *(Análise Executiva da Safra)*:
   - **Panorama da Lavoura:** cards de **Safra Líquida (`@`)**, **Perda Sanitária (`@` e `%`)**, **Produtividade (`@/ha`)** e barra de **Aproveitamento da Lavoura (`%`)**.
   - **Produção por Quadra / Roça:** ranking visual comparando arrobas, produtividade e status sanitário de cada quadra (com toque direto para o histórico).
   - **Radiografia Fitossanitária & Manejo:** gráfico Donut com distribuição percentual das doenças e plano de manejo recomendado para Podridão Parda, Vassoura de Bruxa e Monilíase.
   - **Projeção Comercial & Logística:** simulador interativo com campo de **Cotação (`R$/@`)** que estima **Receita Líquida (`NFS`)**, **Impacto Financeiro das Doenças (`R$`)** e volume convertido em **`kg`** e **`sacas 60kg`** para planejamento de colheita e contratos.

### 4.4. Backup, Restauração (`MicroSD` / `Nuvem`) e Modo Demonstração
No ícone de **nuvem** no canto superior direito da tela inicial:
- **`Salvar no Aparelho / MicroSD (.db)`:** exporta uma cópia completa do banco para armazenamento local ou cartão MicroSD.
- **`Enviar para Nuvem / Compartilhar (.db)`:** envia o arquivo `.db` para Google Drive, e-mail ou WhatsApp.
- **`Selecionar Arquivo .db para Restaurar`:** verifica a integridade do arquivo antes de substituir os dados locais, protegendo contra arquivos corrompidos.
- **`Modo Apresentação Executiva` -> `Carregar Fazenda "Sempre Viva"`:** popula instantaneamente a fazenda modelo com as quadras **`Topo do Morro`**, **`Jatium`** e **`Peroto do Rio`** (e série de 6 meses) sem alterar as demais fazendas já cadastradas.

---

## 5. Checklist de Validação Funcional (Homologação)

- [ ] **Cadastro e Parâmetros:** Confirmar fazenda (`Sempre Viva`) e quadras (`Topo do Morro` `A=3 ha, NPT=2500, FA=300, NPF=20`; `Jatium`; `Peroto do Rio`).
- [ ] **Amostragem Offline + IA:** Ativar **Modo Avião**, importar uma imagem pela **`Galeria`** ou capturar em campo e validar a detecção offline de frutos sadios e doentes + revisão manual.
- [ ] **Pausa e Retomada:** Testar **`Salvar rascunho e sair`** durante uma sessão e retomar sem perda de plantas.
- [ ] **Fórmulas (`NFT` vs. `NFS`):** Conferir `Produção = ((NF / NPF) × NPT) / FA`, `Produtividade = Produção / A` e `Perdas = (NFD / NFT) × 100`.
- [ ] **Relatório `Parcial` e WhatsApp:** Validar filtros, tabela com `Npla`, semáforo fitossanitário, `Disclaimer` e geração/envio de PDF no WhatsApp.
- [ ] **Produção Real (`Histórico`) e `Cumulativo`:** Lançar valor em `+ Informar Produção Real (@)` no **`Histórico`** e verificar a atualização do gráfico `Estimado vs. Real` em **`Cumulativo`**.
- [ ] **`Painel` Executivo:** Conferir KPIs, barras por quadra, Donut de sanidade com recomendações de manejo e simulação comercial em `R$/@`, `kg` e `sacas 60kg`.
- [ ] **Backup `.db`:** Testar exportação local/nuvem e validação de integridade na restauração.
