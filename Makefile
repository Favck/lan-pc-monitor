.PHONY: server client

server:
	mvn compile exec:java -Dexec.mainClass="server.ServerApp"
client:
	mvn compile exec:java -Dexec.mainClass="client.AgentApp"