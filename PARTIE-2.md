# Partie 2 : agent AI, MCP et Telegram

```
Postman / navigateur ─┐
                      ├─> ai-agent :8090 ──MCP──> customer-service :8081/mcp
Telegram ─────────────┘       │        └──MCP──> ebank-service    :8082/mcp ──Feign──> customer-service
                              └──> OpenAI
```

## 1. Variables d'environnement

IntelliJ : Run > Edit Configurations > AiAgentApplication > Environment variables.

| Variable | Obligatoire | Valeur |
|---|---|---|
| `OPENAI_API_KEY` | oui | cle creee sur platform.openai.com |
| `TELEGRAM_BOT_TOKEN` | pour Telegram | token donne par @BotFather |
| `TELEGRAM_ALLOWED_CHAT_IDS` | non | ids autorises, separes par des virgules |

Ne mettez jamais ces valeurs dans `application.properties` : le depot est public.

## 2. Ordre de demarrage

1. discovery-service (8761)
2. customer-service (8081)
3. ebank-service (8082)
4. gateway-service (8888)
5. ai-agent (8090), en dernier : il se connecte aux deux serveurs MCP au demarrage et echoue s'ils sont absents

## 3. Tester les serveurs MCP

Avec Node.js installe :

```
npx @modelcontextprotocol/inspector
```

- Transport : `Streamable HTTP`
- URL : `http://localhost:8081/mcp`, puis `http://localhost:8082/mcp`
- Connect > Tools > List Tools, puis lancer un outil

| Service | Outils |
|---|---|
| customer-service | `getAllCustomers`, `getCustomerById`, `createCustomer` |
| ebank-service | `getAllAccounts`, `getAccountById`, `getAccountsByCustomerId`, `createAccount` |

## 4. Tester le chatbot en REST

```
GET http://localhost:8090/chat?message=Liste les clients
GET http://localhost:8090/chat?message=Quels sont les comptes de Sara ?&conversationId=test1
GET http://localhost:8090/chat?message=Et son solde ?&conversationId=test1
```

La troisieme requete teste la memoire : elle ne marche qu'avec le meme `conversationId`.
Via la gateway : `http://localhost:8888/chat?message=...`

## 5. Tester avec Telegram

1. Dans Telegram, ouvrir @BotFather, envoyer `/newbot`, choisir un nom et copier le token
2. Le mettre dans `TELEGRAM_BOT_TOKEN` et relancer ai-agent
3. Le log doit afficher `Bot Telegram demarre`
4. Ouvrir le bot, envoyer `/start`, puis `Quels sont les comptes d'Oussama ?`

Sans `TELEGRAM_ALLOWED_CHAT_IDS`, toute personne qui trouve le bot peut l'utiliser.

## 6. Problemes frequents

| Symptome | Cause probable |
|---|---|
| `Could not resolve placeholder 'OPENAI_API_KEY'` | variable absente de la configuration de lancement |
| ai-agent s'arrete avec une erreur MCP | customer-service ou ebank-service n'est pas demarre |
| Erreur OpenAI 401 | cle invalide |
| Erreur OpenAI 429 | quota ou credit epuise |
| Titulaire « Not available » | circuit breaker : customer-service ne repond pas, ou client inexistant |
| Telegram en erreur toutes les 5 s | token invalide, ou bot deja lance ailleurs |
