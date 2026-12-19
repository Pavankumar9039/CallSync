import { HttpTransportType, HubConnection, HubConnectionBuilder } from '@microsoft/signalr'
import { apiBase } from './api'

export function createCallHubConnection(accessToken?: string): HubConnection {
  const builder = new HubConnectionBuilder()
    .withUrl(`${apiBase}/hubs/calls`, {
      transport: HttpTransportType.WebSockets,
      ...(accessToken ? { accessTokenFactory: () => accessToken } : {}),
    })
    .withAutomaticReconnect()

  return builder.build()
}
