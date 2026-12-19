FROM mcr.microsoft.com/dotnet/sdk:10.0 AS build
WORKDIR /src
COPY CallBridge.slnx ./
COPY src/ ./src/
COPY tests/ ./tests/
RUN dotnet restore src/CallBridge.Api/CallBridge.Api.csproj
COPY . .
RUN dotnet publish src/CallBridge.Api/CallBridge.Api.csproj -c Release -o /app

FROM mcr.microsoft.com/dotnet/aspnet:10.0
WORKDIR /app
COPY --from=build /app .
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "export ASPNETCORE_URLS=http://0.0.0.0:${PORT:-8080} && exec dotnet CallBridge.Api.dll"]
