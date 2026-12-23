package umlgen.sample;

import java.util.*;

import lombok.*;

public class Customer {
    @Getter @Setter
    private CustomerName name;
    private Map<String, List<Account<?>>> accounts;
}
