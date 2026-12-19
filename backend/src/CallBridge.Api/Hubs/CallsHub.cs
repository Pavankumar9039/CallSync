using Microsoft.AspNetCore.SignalR;

namespace CallBridge.Api.Hubs;

public class CallsHub : Hub
{
    public Task RegisterDesktopClient()
    {
        var group = $"user-{Context.UserIdentifier ?? Context.ConnectionId}";
        return Groups.AddToGroupAsync(Context.ConnectionId, group);
    }
}
