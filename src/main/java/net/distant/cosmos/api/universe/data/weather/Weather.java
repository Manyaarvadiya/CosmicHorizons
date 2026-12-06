package net.distant.cosmos.api.universe.data.weather;

// higher documentation will be covered later when fix - making the editor
// holds the weathers
public class Weather {

    public Aurora aurora;
    public Meteor meteor;
    public Storm storm;

    public boolean isEmpty() {
        return aurora == null && meteor == null && storm == null;
    }
}
