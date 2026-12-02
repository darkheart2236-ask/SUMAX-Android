# SUMAX gateway deployment

Deploy this directory as a Docker service with HTTPS termination. Set OPENAI_API_KEY, SUMAX_TOKEN (a long random secret), and OPENAI_MODEL (a model available to your API project) in the host secret settings. PORT defaults to 8080. Never commit credentials. Restrict access and configure provider spending limits and host rate limiting before exposing the service.

Verify GET /health returns {"ok":true}. In SUMAX Settings > AI gateway enter the deployed HTTPS URL ending in /chat and the gateway token. Test a chat, follow-up, and offline command. Health alone does not verify AI credentials or model access.
