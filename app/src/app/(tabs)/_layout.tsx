import { Tabs } from 'expo-router';
import { Ionicons } from '@expo/vector-icons';

import { AuthGuard } from '@/components/auth-guard';
import { Palette } from '@/constants/theme';

import { type ColorValue } from 'react-native';

type IoniconName = React.ComponentProps<typeof Ionicons>['name'];

function TabIcon({ name, color }: { name: IoniconName; color: ColorValue }) {
  return <Ionicons name={name} size={24} color={typeof color === 'string' ? color : Palette.navy} />;
}

export default function TabLayout() {
  return (
    <AuthGuard>
      <Tabs
        screenOptions={{
          headerStyle: { backgroundColor: Palette.background },
          headerTintColor: Palette.navy,
          headerTitleStyle: { color: Palette.navy, fontWeight: '700' },
          tabBarActiveTintColor: Palette.gold,
          tabBarInactiveTintColor: Palette.textSecondary,
          tabBarStyle: {
            backgroundColor: Palette.background,
            borderTopColor: Palette.border,
            borderTopWidth: 1,
          },
        }}
      >
        <Tabs.Screen
          name="index"
          options={{
            title: 'Dashboard',
            tabBarIcon: ({ color }) => <TabIcon name="grid-outline" color={color ?? Palette.navy} />,
          }}
        />
        <Tabs.Screen
          name="cases"
          options={{
            title: 'Cases',
            tabBarIcon: ({ color }) => <TabIcon name="briefcase-outline" color={color ?? Palette.navy} />,
          }}
        />
        <Tabs.Screen
          name="diary"
          options={{
            title: 'Diary',
            tabBarIcon: ({ color }) => <TabIcon name="book-outline" color={color ?? Palette.navy} />,
          }}
        />
        <Tabs.Screen
          name="calendar"
          options={{
            title: 'Calendar',
            tabBarIcon: ({ color }) => <TabIcon name="calendar-outline" color={color ?? Palette.navy} />,
          }}
        />
        <Tabs.Screen
          name="more"
          options={{
            title: 'More',
            tabBarIcon: ({ color }) => <TabIcon name="menu-outline" color={color ?? Palette.navy} />,
          }}
        />
      </Tabs>
    </AuthGuard>
  );
}
