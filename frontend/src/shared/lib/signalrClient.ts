import { HttpTransportType, HubConnection, HubConnectionBuilder } from '@microsoft/signalr'

export function createCallHubConnection(accessToken?: string): HubConnection {
  const builder = new HubConnectionBuilder()
    .withUrl('/hubs/calls', {
      transport: HttpTransportType.WebSockets,
      ...(accessToken ? { accessTokenFactory: () => accessToken } : {}),
    })
    .withAutomaticReconnect()

  return builder.build()
}
