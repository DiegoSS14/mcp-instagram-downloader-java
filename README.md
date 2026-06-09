# Instagram Downloader MCP

MCP em Java para baixar vídeos públicos do Instagram sem autenticação.

## O que ele faz

- Recebe uma URL de perfil público ou de vídeo/reel do Instagram.
- Resolve o primeiro vídeo público disponível no perfil, ou o vídeo apontado pela URL.
- Baixa o MP4 para `resources/videos/{nome-do-perfil}`.
- Cria ou atualiza `resources/videos/{nome-do-perfil}/lista.csv` com:
  - visualizações
  - likes
  - comentários

## Requisitos

- Java 21
- Maven 3.9+

## Build

```bash
mvn test
mvn package
```

O `mvn package` gera um JAR executável em `target/instagram-downloader-mcp-1.0.0.jar`.

## Execução

O servidor MCP usa STDIO e não exige autenticação.

```bash
java -jar target/instagram-downloader-mcp-1.0.0.jar
```

## Testar no Copilot do VS Code

1. Rode `mvn package` para gerar o JAR em `target/instagram-downloader-mcp-1.0.0.jar`.
2. Abra o workspace no VS Code com esta pasta como projeto raiz.
3. Abra o comando `MCP: List Servers` e confirme que o servidor `instagram-downloader` aparece como habilitado.
4. Se for a primeira vez, aceite a confiança no servidor local.
5. Abra o Chat do Copilot e peça algo como: "use o servidor instagram-downloader para baixar o video do perfil https://www.instagram.com/<perfil>/".
6. Verifique se foram criados `resources/videos/<perfil>/` e `resources/videos/<perfil>/lista.csv`.

Se o servidor nao aparecer, abra `.vscode/mcp.json` e use o comando `MCP: Open Workspace Folder Configuration` para revisar a configuracao.

## Tool disponível

- `download-instagram-video`

### Entrada

```json
{
  "url": "https://www.instagram.com/reel/ABC123/"
}
```

## Saída

- Vídeo: `resources/videos/{perfil}/{arquivo}.mp4`
- CSV: `resources/videos/{perfil}/lista.csv`

## Observações

- O projeto foi organizado com uma separação simples de camadas para facilitar manutenção e testes.
- A extração dos dados depende do HTML público do Instagram, então a estrutura da página pode exigir ajustes ao longo do tempo.
