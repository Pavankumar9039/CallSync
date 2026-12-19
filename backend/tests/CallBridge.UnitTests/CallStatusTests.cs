using CallBridge.Domain.Enums;

namespace CallBridge.UnitTests;

public class CallStatusTests
{
    [Theory]
    [InlineData("Ringing")]
    [InlineData("Answered")]
    [InlineData("NotAnswered")]
    [InlineData("Missed")]
    [InlineData("Rejected")]
    [InlineData("Ended")]
    [InlineData("Cancelled")]
    [InlineData("Withheld")]
    public void CallStatus_Members_Are_Defined(string name) =>
        Assert.Equal(name, Enum.Parse<CallStatus>(name).ToString());
}
